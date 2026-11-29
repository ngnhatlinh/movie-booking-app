<<<<<<< HEAD
--   admin      / Admin@123   (ADMIN)
--   khachhang1 / 123456      (CUSTOMER)
-- Mật khẩu được băm bằng PBKDF2-HMAC-SHA256, định dạng:
--   <số vòng lặp>:<salt base64>:<hash base64>
-- Code Java (PasswordUtil) kiểm tra theo đúng định dạng này.

IF DB_ID(N'MovieBookingDB') IS NULL
    CREATE DATABASE MovieBookingDB;
GO

USE MovieBookingDB;
GO

-- ---------------------------------------------------------------------
-- 1. Xóa bảng cũ (theo thứ tự phụ thuộc khóa ngoại)
-- ---------------------------------------------------------------------
IF OBJECT_ID(N'dbo.Payments', N'U')      IS NOT NULL DROP TABLE dbo.Payments;
IF OBJECT_ID(N'dbo.TicketDetails', N'U') IS NOT NULL DROP TABLE dbo.TicketDetails;
IF OBJECT_ID(N'dbo.Tickets', N'U')       IS NOT NULL DROP TABLE dbo.Tickets;
IF OBJECT_ID(N'dbo.Showtimes', N'U')     IS NOT NULL DROP TABLE dbo.Showtimes;
IF OBJECT_ID(N'dbo.Seats', N'U')         IS NOT NULL DROP TABLE dbo.Seats;
IF OBJECT_ID(N'dbo.Rooms', N'U')         IS NOT NULL DROP TABLE dbo.Rooms;
IF OBJECT_ID(N'dbo.Movies', N'U')        IS NOT NULL DROP TABLE dbo.Movies;
IF OBJECT_ID(N'dbo.Settings', N'U')      IS NOT NULL DROP TABLE dbo.Settings;
IF OBJECT_ID(N'dbo.Users', N'U')         IS NOT NULL DROP TABLE dbo.Users;
GO

-- ---------------------------------------------------------------------
-- 2. Tạo bảng
-- ---------------------------------------------------------------------

-- Người dùng (khách hàng và quản trị viên)
CREATE TABLE dbo.Users (
    UserID       INT           IDENTITY(1,1) CONSTRAINT PK_Users PRIMARY KEY,
    Username     VARCHAR(50)   NOT NULL CONSTRAINT UQ_Users_Username UNIQUE,
    PasswordHash VARCHAR(255)  NOT NULL,
    FullName     NVARCHAR(100) NOT NULL,
    Phone        VARCHAR(15)   NULL,
    Role         VARCHAR(10)   NOT NULL CONSTRAINT DF_Users_Role DEFAULT 'CUSTOMER',
    IsActive     BIT           NOT NULL CONSTRAINT DF_Users_IsActive DEFAULT 1,
    CreatedAt    DATETIME      NOT NULL CONSTRAINT DF_Users_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT CK_Users_Role     CHECK (Role IN ('ADMIN', 'CUSTOMER')),
    CONSTRAINT CK_Users_Username CHECK (LEN(Username) >= 3)
);
GO

-- Phim (không xóa cứng; ẩn bằng IsActive = 0)
CREATE TABLE dbo.Movies (
    MovieID     INT            IDENTITY(1,1) CONSTRAINT PK_Movies PRIMARY KEY,
    Title       NVARCHAR(150)  NOT NULL,
    Genre       NVARCHAR(100)  NULL,
    Duration    INT            NOT NULL,            -- phút
    Director    NVARCHAR(100)  NULL,
    PosterPath  NVARCHAR(260)  NULL,                -- đường dẫn file ảnh
    Description NVARCHAR(MAX)  NULL,
    IsActive    BIT            NOT NULL CONSTRAINT DF_Movies_IsActive DEFAULT 1,
    CreatedAt   DATETIME       NOT NULL CONSTRAINT DF_Movies_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT CK_Movies_Duration CHECK (Duration > 0)
);
GO

-- Phòng chiếu
CREATE TABLE dbo.Rooms (
    RoomID    INT           IDENTITY(1,1) CONSTRAINT PK_Rooms PRIMARY KEY,
    RoomName  NVARCHAR(50)  NOT NULL CONSTRAINT UQ_Rooms_RoomName UNIQUE,
    IsActive  BIT           NOT NULL CONSTRAINT DF_Rooms_IsActive DEFAULT 1,
    CreatedAt DATETIME      NOT NULL CONSTRAINT DF_Rooms_CreatedAt DEFAULT GETDATE()
);
GO

-- Ghế (thuộc một phòng; không trùng số ghế trong cùng phòng)
CREATE TABLE dbo.Seats (
    SeatID     INT           IDENTITY(1,1) CONSTRAINT PK_Seats PRIMARY KEY,
    RoomID     INT           NOT NULL,
    SeatNumber VARCHAR(10)   NOT NULL,              -- A1, A2, ... D5
    SeatType   VARCHAR(10)   NOT NULL CONSTRAINT DF_Seats_SeatType DEFAULT 'STANDARD',
    Surcharge  DECIMAL(10,2) NOT NULL CONSTRAINT DF_Seats_Surcharge DEFAULT 0,
    IsActive   BIT           NOT NULL CONSTRAINT DF_Seats_IsActive DEFAULT 1,
    CONSTRAINT FK_Seats_Rooms FOREIGN KEY (RoomID) REFERENCES dbo.Rooms(RoomID),
    CONSTRAINT UQ_Seats_Room_Number UNIQUE (RoomID, SeatNumber),
    CONSTRAINT CK_Seats_Type      CHECK (SeatType IN ('STANDARD', 'VIP')),
    CONSTRAINT CK_Seats_Surcharge CHECK (Surcharge >= 0)
);
GO

-- Suất chiếu
CREATE TABLE dbo.Showtimes (
    ShowtimeID INT            IDENTITY(1,1) CONSTRAINT PK_Showtimes PRIMARY KEY,
    MovieID    INT            NOT NULL,
    RoomID     INT            NOT NULL,
    StartTime  DATETIME       NOT NULL,
    EndTime    DATETIME       NOT NULL,            -- StartTime + Duration phim (ứng dụng tính)
    BasePrice  DECIMAL(10,2)  NOT NULL,
    IsActive   BIT            NOT NULL CONSTRAINT DF_Showtimes_IsActive DEFAULT 1,
    CreatedAt  DATETIME       NOT NULL CONSTRAINT DF_Showtimes_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT FK_Showtimes_Movies FOREIGN KEY (MovieID) REFERENCES dbo.Movies(MovieID),
    CONSTRAINT FK_Showtimes_Rooms  FOREIGN KEY (RoomID)  REFERENCES dbo.Rooms(RoomID),
    CONSTRAINT CK_Showtimes_Price  CHECK (BasePrice > 0),
    CONSTRAINT CK_Showtimes_Time   CHECK (EndTime > StartTime)
);
GO

-- Vé (trạng thái đặt vé). Trạng thái thanh toán nằm ở bảng Payments.
CREATE TABLE dbo.Tickets (
    TicketID    INT           IDENTITY(1,1) CONSTRAINT PK_Tickets PRIMARY KEY,
    TicketCode  VARCHAR(20)   NOT NULL CONSTRAINT UQ_Tickets_Code UNIQUE,
    UserID      INT           NOT NULL,
    ShowtimeID  INT           NOT NULL,
    Status      VARCHAR(15)   NOT NULL CONSTRAINT DF_Tickets_Status DEFAULT 'PENDING',
    TotalAmount DECIMAL(12,2) NOT NULL,
    CreatedAt   DATETIME      NOT NULL CONSTRAINT DF_Tickets_CreatedAt DEFAULT GETDATE(),
    ExpiresAt   DATETIME      NULL,                 -- hạn giữ ghế (chỉ dùng khi PENDING)
    ConfirmedAt DATETIME      NULL,
    CancelledAt DATETIME      NULL,
    CONSTRAINT FK_Tickets_Users     FOREIGN KEY (UserID)     REFERENCES dbo.Users(UserID),
    CONSTRAINT FK_Tickets_Showtimes FOREIGN KEY (ShowtimeID) REFERENCES dbo.Showtimes(ShowtimeID),
    -- Cặp (TicketID, ShowtimeID) dùng làm khóa ngoại kép cho TicketDetails
    CONSTRAINT UQ_Tickets_Id_Showtime UNIQUE (TicketID, ShowtimeID),
    CONSTRAINT CK_Tickets_Status CHECK (Status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    CONSTRAINT CK_Tickets_Amount CHECK (TotalAmount >= 0)
);
GO

CREATE INDEX IX_Tickets_User     ON dbo.Tickets (UserID, CreatedAt);
CREATE INDEX IX_Tickets_Showtime ON dbo.Tickets (ShowtimeID, Status);
GO

-- Chi tiết ghế trong vé
-- IsOccupied = 1: ghế đang bị giữ hoặc đã bán cho suất chiếu này.
-- Khi vé bị hủy hoặc hết hạn giữ, ứng dụng đặt IsOccupied = 0 để trả ghế.
CREATE TABLE dbo.TicketDetails (
    DetailID   INT           IDENTITY(1,1) CONSTRAINT PK_TicketDetails PRIMARY KEY,
    TicketID   INT           NOT NULL,
    ShowtimeID INT           NOT NULL,
    SeatID     INT           NOT NULL,
    Price      DECIMAL(10,2) NOT NULL,
    IsOccupied BIT           NOT NULL CONSTRAINT DF_TicketDetails_IsOccupied DEFAULT 1,
    CONSTRAINT FK_TicketDetails_Ticket_Showtime
        FOREIGN KEY (TicketID, ShowtimeID) REFERENCES dbo.Tickets(TicketID, ShowtimeID),
    CONSTRAINT FK_TicketDetails_Seats FOREIGN KEY (SeatID) REFERENCES dbo.Seats(SeatID),
    CONSTRAINT CK_TicketDetails_Price CHECK (Price >= 0)
);
GO

-- Chặn đặt trùng ghế ở tầng CSDL: một ghế chỉ được bị chiếm một lần trong một suất chiếu
CREATE UNIQUE INDEX UX_TicketDetails_ActiveSeat
    ON dbo.TicketDetails (ShowtimeID, SeatID)
    WHERE IsOccupied = 1;
GO

CREATE INDEX IX_TicketDetails_Ticket ON dbo.TicketDetails (TicketID);
GO

-- Thanh toán (tách khỏi trạng thái vé)
CREATE TABLE dbo.Payments (
    PaymentID  INT           IDENTITY(1,1) CONSTRAINT PK_Payments PRIMARY KEY,
    TicketID   INT           NOT NULL,
    Method     VARCHAR(10)   NOT NULL,              -- CASH | CARD | EWALLET
    Amount     DECIMAL(12,2) NOT NULL,
    Status     VARCHAR(10)   NOT NULL CONSTRAINT DF_Payments_Status DEFAULT 'PENDING',
    PaidAt     DATETIME      NULL,
    RefundedAt DATETIME      NULL,
    CreatedAt  DATETIME      NOT NULL CONSTRAINT DF_Payments_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT FK_Payments_Tickets FOREIGN KEY (TicketID) REFERENCES dbo.Tickets(TicketID),
    CONSTRAINT CK_Payments_Method CHECK (Method IN ('CASH', 'CARD', 'EWALLET')),
    CONSTRAINT CK_Payments_Status CHECK (Status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED')),
    CONSTRAINT CK_Payments_Amount CHECK (Amount >= 0)
);
GO

CREATE INDEX IX_Payments_Ticket ON dbo.Payments (TicketID);
GO

-- Cấu hình hệ thống (thời gian giữ ghế, thời gian được phép hủy, thời gian dọn phòng)
CREATE TABLE dbo.Settings (
    SettingKey   VARCHAR(50)   NOT NULL CONSTRAINT PK_Settings PRIMARY KEY,
    SettingValue NVARCHAR(200) NOT NULL,
    Description  NVARCHAR(200) NULL
);
GO

-- ---------------------------------------------------------------------
-- 3. Dữ liệu mẫu
-- ---------------------------------------------------------------------

INSERT INTO dbo.Settings (SettingKey, SettingValue, Description) VALUES
('HOLD_MINUTES',          N'10',  N'Số phút giữ ghế sau khi chọn ghế, trước khi thanh toán'),
('CANCEL_BEFORE_MINUTES', N'120', N'Khách chỉ được hủy vé nếu còn ít nhất số phút này trước giờ chiếu'),
('CLEANUP_MINUTES',       N'15',  N'Khoảng thời gian dọn phòng giữa hai suất chiếu cùng phòng');

-- Mật khẩu đã băm bằng PBKDF2 (xem ghi chú đầu file)
INSERT INTO dbo.Users (Username, PasswordHash, FullName, Phone, Role) VALUES
('admin',
 '65536:HhdNeHbBdPWehoSD7HeKgA==:mKrTbKkFW+JuDpDYQrSLsJzI9ihTTnvwFCLNDpygzvE=',
 N'Quản trị viên', '0901234567', 'ADMIN'),
('khachhang1',
 '65536:atK3cbh6wOzWRDvkdstz/g==:KswO4jVKmTTLFAH8eWP+zlQlnIMAXKrw0YjhfsLCd40=',
 N'Nguyễn Văn A', '0987654321', 'CUSTOMER');

INSERT INTO dbo.Movies (Title, Genre, Duration, Director, Description) VALUES
(N'Mai',                      N'Tâm lý, Tình cảm',                131, N'Trấn Thành',        N'Câu chuyện về cuộc đời của Mai.'),
(N'Dune: Hành Tinh Cát 2',    N'Khoa học viễn tưởng, Hành động', 166, N'Denis Villeneuve',  N'Hành trình báo thù của Paul Atreides.'),
(N'Exhuma: Quật Mộ Trùng Ma', N'Kinh dị, Bí ẩn',                  134, N'Jang Jae-hyun',     N'Những hiện tượng kỳ bí khi di dời ngôi mộ cổ.');

INSERT INTO dbo.Rooms (RoomName) VALUES (N'Phòng 01'), (N'Phòng 02');

-- Mỗi phòng 20 ghế: hàng A, B thường; hàng C, D VIP (phụ thu 15.000 đ)
INSERT INTO dbo.Seats (RoomID, SeatNumber, SeatType, Surcharge)
SELECT rm.RoomID,
       rw.RowLabel + CAST(nm.Num AS VARCHAR(2)),
       CASE WHEN rw.RowLabel IN ('C', 'D') THEN 'VIP' ELSE 'STANDARD' END,
       CASE WHEN rw.RowLabel IN ('C', 'D') THEN 15000 ELSE 0 END
FROM dbo.Rooms AS rm
CROSS JOIN (VALUES ('A'), ('B'), ('C'), ('D')) AS rw(RowLabel)
CROSS JOIN (VALUES (1), (2), (3), (4), (5))    AS nm(Num);
GO

-- Suất chiếu tính theo ngày chạy script (luôn ở tương lai)
DECLARE @Base DATETIME = DATEADD(DAY, 1, CAST(CAST(GETDATE() AS DATE) AS DATETIME));

INSERT INTO dbo.Showtimes (MovieID, RoomID, StartTime, EndTime, BasePrice)
SELECT v.MovieID, v.RoomID, v.StartTime,
       DATEADD(MINUTE, m.Duration, v.StartTime),
       v.BasePrice
FROM (VALUES
        (1, 1, DATEADD(HOUR, 19, @Base),                  75000),   -- Mai, phòng 01
        (2, 1, DATEADD(HOUR, 22, @Base),                  85000),   -- Dune, phòng 01
        (3, 2, DATEADD(HOUR, 20, @Base),                  80000),   -- Exhuma, phòng 02
        (1, 2, DATEADD(HOUR, 18, DATEADD(DAY, 1, @Base)), 75000)    -- Mai, phòng 02, hôm sau
     ) AS v(MovieID, RoomID, StartTime, BasePrice)
JOIN dbo.Movies AS m ON m.MovieID = v.MovieID;
GO

-- Vé mẫu: khachhang1 đã thanh toán ghế C2, C3 phòng 01 ở suất đầu tiên
DECLARE @CustomerID INT = (SELECT UserID FROM dbo.Users WHERE Username = N'khachhang1');
DECLARE @ShowtimeID INT = (SELECT TOP 1 ShowtimeID FROM dbo.Showtimes
                           WHERE MovieID = 1 AND RoomID = 1 ORDER BY StartTime);
DECLARE @TicketID   INT;

INSERT INTO dbo.Tickets (TicketCode, UserID, ShowtimeID, Status, TotalAmount, ConfirmedAt)
VALUES (N'MBK-SAMPLE-0001', @CustomerID, @ShowtimeID, 'CONFIRMED', 180000, GETDATE());
SET @TicketID = SCOPE_IDENTITY();

INSERT INTO dbo.TicketDetails (TicketID, ShowtimeID, SeatID, Price, IsOccupied)
SELECT @TicketID, @ShowtimeID, s.SeatID, 90000, 1
FROM dbo.Seats AS s
WHERE s.RoomID = 1 AND s.SeatNumber IN ('C2', 'C3');

INSERT INTO dbo.Payments (TicketID, Method, Amount, Status, PaidAt)
VALUES (@TicketID, 'CARD', 180000, 'SUCCESS', GETDATE());
GO

PRINT N'Tạo database MovieBookingDB thành công.';
=======
--   admin      / Admin@123   (ADMIN)
--   khachhang1 / 123456      (CUSTOMER)
-- Mật khẩu được băm bằng PBKDF2-HMAC-SHA256, định dạng:
--   <số vòng lặp>:<salt base64>:<hash base64>
-- Code Java (PasswordUtil) kiểm tra theo đúng định dạng này.

IF DB_ID(N'MovieBookingDB') IS NULL
    CREATE DATABASE MovieBookingDB;
GO

USE MovieBookingDB;
GO

-- ---------------------------------------------------------------------
-- 1. Xóa bảng cũ (theo thứ tự phụ thuộc khóa ngoại)
-- ---------------------------------------------------------------------
IF OBJECT_ID(N'dbo.Payments', N'U')      IS NOT NULL DROP TABLE dbo.Payments;
IF OBJECT_ID(N'dbo.TicketDetails', N'U') IS NOT NULL DROP TABLE dbo.TicketDetails;
IF OBJECT_ID(N'dbo.Tickets', N'U')       IS NOT NULL DROP TABLE dbo.Tickets;
IF OBJECT_ID(N'dbo.Showtimes', N'U')     IS NOT NULL DROP TABLE dbo.Showtimes;
IF OBJECT_ID(N'dbo.Seats', N'U')         IS NOT NULL DROP TABLE dbo.Seats;
IF OBJECT_ID(N'dbo.Rooms', N'U')         IS NOT NULL DROP TABLE dbo.Rooms;
IF OBJECT_ID(N'dbo.Movies', N'U')        IS NOT NULL DROP TABLE dbo.Movies;
IF OBJECT_ID(N'dbo.Settings', N'U')      IS NOT NULL DROP TABLE dbo.Settings;
IF OBJECT_ID(N'dbo.Users', N'U')         IS NOT NULL DROP TABLE dbo.Users;
GO

-- ---------------------------------------------------------------------
-- 2. Tạo bảng
-- ---------------------------------------------------------------------

-- Người dùng (khách hàng và quản trị viên)
CREATE TABLE dbo.Users (
    UserID       INT           IDENTITY(1,1) CONSTRAINT PK_Users PRIMARY KEY,
    Username     VARCHAR(50)   NOT NULL CONSTRAINT UQ_Users_Username UNIQUE,
    PasswordHash VARCHAR(255)  NOT NULL,
    FullName     NVARCHAR(100) NOT NULL,
    Phone        VARCHAR(15)   NULL,
    Role         VARCHAR(10)   NOT NULL CONSTRAINT DF_Users_Role DEFAULT 'CUSTOMER',
    IsActive     BIT           NOT NULL CONSTRAINT DF_Users_IsActive DEFAULT 1,
    CreatedAt    DATETIME      NOT NULL CONSTRAINT DF_Users_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT CK_Users_Role     CHECK (Role IN ('ADMIN', 'CUSTOMER')),
    CONSTRAINT CK_Users_Username CHECK (LEN(Username) >= 3)
);
GO

-- Phim (không xóa cứng; ẩn bằng IsActive = 0)
CREATE TABLE dbo.Movies (
    MovieID     INT            IDENTITY(1,1) CONSTRAINT PK_Movies PRIMARY KEY,
    Title       NVARCHAR(150)  NOT NULL,
    Genre       NVARCHAR(100)  NULL,
    Duration    INT            NOT NULL,            -- phút
    Director    NVARCHAR(100)  NULL,
    PosterPath  NVARCHAR(260)  NULL,                -- đường dẫn file ảnh
    Description NVARCHAR(MAX)  NULL,
    IsActive    BIT            NOT NULL CONSTRAINT DF_Movies_IsActive DEFAULT 1,
    CreatedAt   DATETIME       NOT NULL CONSTRAINT DF_Movies_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT CK_Movies_Duration CHECK (Duration > 0)
);
GO

-- Phòng chiếu
CREATE TABLE dbo.Rooms (
    RoomID    INT           IDENTITY(1,1) CONSTRAINT PK_Rooms PRIMARY KEY,
    RoomName  NVARCHAR(50)  NOT NULL CONSTRAINT UQ_Rooms_RoomName UNIQUE,
    IsActive  BIT           NOT NULL CONSTRAINT DF_Rooms_IsActive DEFAULT 1,
    CreatedAt DATETIME      NOT NULL CONSTRAINT DF_Rooms_CreatedAt DEFAULT GETDATE()
);
GO

-- Ghế (thuộc một phòng; không trùng số ghế trong cùng phòng)
CREATE TABLE dbo.Seats (
    SeatID     INT           IDENTITY(1,1) CONSTRAINT PK_Seats PRIMARY KEY,
    RoomID     INT           NOT NULL,
    SeatNumber VARCHAR(10)   NOT NULL,              -- A1, A2, ... D5
    SeatType   VARCHAR(10)   NOT NULL CONSTRAINT DF_Seats_SeatType DEFAULT 'STANDARD',
    Surcharge  DECIMAL(10,2) NOT NULL CONSTRAINT DF_Seats_Surcharge DEFAULT 0,
    IsActive   BIT           NOT NULL CONSTRAINT DF_Seats_IsActive DEFAULT 1,
    CONSTRAINT FK_Seats_Rooms FOREIGN KEY (RoomID) REFERENCES dbo.Rooms(RoomID),
    CONSTRAINT UQ_Seats_Room_Number UNIQUE (RoomID, SeatNumber),
    CONSTRAINT CK_Seats_Type      CHECK (SeatType IN ('STANDARD', 'VIP')),
    CONSTRAINT CK_Seats_Surcharge CHECK (Surcharge >= 0)
);
GO

-- Suất chiếu
CREATE TABLE dbo.Showtimes (
    ShowtimeID INT            IDENTITY(1,1) CONSTRAINT PK_Showtimes PRIMARY KEY,
    MovieID    INT            NOT NULL,
    RoomID     INT            NOT NULL,
    StartTime  DATETIME       NOT NULL,
    EndTime    DATETIME       NOT NULL,            -- StartTime + Duration phim (ứng dụng tính)
    BasePrice  DECIMAL(10,2)  NOT NULL,
    IsActive   BIT            NOT NULL CONSTRAINT DF_Showtimes_IsActive DEFAULT 1,
    CreatedAt  DATETIME       NOT NULL CONSTRAINT DF_Showtimes_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT FK_Showtimes_Movies FOREIGN KEY (MovieID) REFERENCES dbo.Movies(MovieID),
    CONSTRAINT FK_Showtimes_Rooms  FOREIGN KEY (RoomID)  REFERENCES dbo.Rooms(RoomID),
    CONSTRAINT CK_Showtimes_Price  CHECK (BasePrice > 0),
    CONSTRAINT CK_Showtimes_Time   CHECK (EndTime > StartTime)
);
GO

-- Vé (trạng thái đặt vé). Trạng thái thanh toán nằm ở bảng Payments.
CREATE TABLE dbo.Tickets (
    TicketID    INT           IDENTITY(1,1) CONSTRAINT PK_Tickets PRIMARY KEY,
    TicketCode  VARCHAR(20)   NOT NULL CONSTRAINT UQ_Tickets_Code UNIQUE,
    UserID      INT           NOT NULL,
    ShowtimeID  INT           NOT NULL,
    Status      VARCHAR(15)   NOT NULL CONSTRAINT DF_Tickets_Status DEFAULT 'PENDING',
    TotalAmount DECIMAL(12,2) NOT NULL,
    CreatedAt   DATETIME      NOT NULL CONSTRAINT DF_Tickets_CreatedAt DEFAULT GETDATE(),
    ExpiresAt   DATETIME      NULL,                 -- hạn giữ ghế (chỉ dùng khi PENDING)
    ConfirmedAt DATETIME      NULL,
    CancelledAt DATETIME      NULL,
    CONSTRAINT FK_Tickets_Users     FOREIGN KEY (UserID)     REFERENCES dbo.Users(UserID),
    CONSTRAINT FK_Tickets_Showtimes FOREIGN KEY (ShowtimeID) REFERENCES dbo.Showtimes(ShowtimeID),
    -- Cặp (TicketID, ShowtimeID) dùng làm khóa ngoại kép cho TicketDetails
    CONSTRAINT UQ_Tickets_Id_Showtime UNIQUE (TicketID, ShowtimeID),
    CONSTRAINT CK_Tickets_Status CHECK (Status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    CONSTRAINT CK_Tickets_Amount CHECK (TotalAmount >= 0)
);
GO

CREATE INDEX IX_Tickets_User     ON dbo.Tickets (UserID, CreatedAt);
CREATE INDEX IX_Tickets_Showtime ON dbo.Tickets (ShowtimeID, Status);
GO

-- Chi tiết ghế trong vé
-- IsOccupied = 1: ghế đang bị giữ hoặc đã bán cho suất chiếu này.
-- Khi vé bị hủy hoặc hết hạn giữ, ứng dụng đặt IsOccupied = 0 để trả ghế.
CREATE TABLE dbo.TicketDetails (
    DetailID   INT           IDENTITY(1,1) CONSTRAINT PK_TicketDetails PRIMARY KEY,
    TicketID   INT           NOT NULL,
    ShowtimeID INT           NOT NULL,
    SeatID     INT           NOT NULL,
    Price      DECIMAL(10,2) NOT NULL,
    IsOccupied BIT           NOT NULL CONSTRAINT DF_TicketDetails_IsOccupied DEFAULT 1,
    CONSTRAINT FK_TicketDetails_Ticket_Showtime
        FOREIGN KEY (TicketID, ShowtimeID) REFERENCES dbo.Tickets(TicketID, ShowtimeID),
    CONSTRAINT FK_TicketDetails_Seats FOREIGN KEY (SeatID) REFERENCES dbo.Seats(SeatID),
    CONSTRAINT CK_TicketDetails_Price CHECK (Price >= 0)
);
GO

-- Chặn đặt trùng ghế ở tầng CSDL: một ghế chỉ được bị chiếm một lần trong một suất chiếu
CREATE UNIQUE INDEX UX_TicketDetails_ActiveSeat
    ON dbo.TicketDetails (ShowtimeID, SeatID)
    WHERE IsOccupied = 1;
GO

CREATE INDEX IX_TicketDetails_Ticket ON dbo.TicketDetails (TicketID);
GO

-- Thanh toán (tách khỏi trạng thái vé)
CREATE TABLE dbo.Payments (
    PaymentID  INT           IDENTITY(1,1) CONSTRAINT PK_Payments PRIMARY KEY,
    TicketID   INT           NOT NULL,
    Method     VARCHAR(10)   NOT NULL,              -- CASH | CARD | EWALLET
    Amount     DECIMAL(12,2) NOT NULL,
    Status     VARCHAR(10)   NOT NULL CONSTRAINT DF_Payments_Status DEFAULT 'PENDING',
    PaidAt     DATETIME      NULL,
    RefundedAt DATETIME      NULL,
    CreatedAt  DATETIME      NOT NULL CONSTRAINT DF_Payments_CreatedAt DEFAULT GETDATE(),
    CONSTRAINT FK_Payments_Tickets FOREIGN KEY (TicketID) REFERENCES dbo.Tickets(TicketID),
    CONSTRAINT CK_Payments_Method CHECK (Method IN ('CASH', 'CARD', 'EWALLET')),
    CONSTRAINT CK_Payments_Status CHECK (Status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED')),
    CONSTRAINT CK_Payments_Amount CHECK (Amount >= 0)
);
GO

CREATE INDEX IX_Payments_Ticket ON dbo.Payments (TicketID);
GO

-- Cấu hình hệ thống (thời gian giữ ghế, thời gian được phép hủy, thời gian dọn phòng)
CREATE TABLE dbo.Settings (
    SettingKey   VARCHAR(50)   NOT NULL CONSTRAINT PK_Settings PRIMARY KEY,
    SettingValue NVARCHAR(200) NOT NULL,
    Description  NVARCHAR(200) NULL
);
GO

-- ---------------------------------------------------------------------
-- 3. Dữ liệu mẫu
-- ---------------------------------------------------------------------

INSERT INTO dbo.Settings (SettingKey, SettingValue, Description) VALUES
('HOLD_MINUTES',          N'10',  N'Số phút giữ ghế sau khi chọn ghế, trước khi thanh toán'),
('CANCEL_BEFORE_MINUTES', N'120', N'Khách chỉ được hủy vé nếu còn ít nhất số phút này trước giờ chiếu'),
('CLEANUP_MINUTES',       N'15',  N'Khoảng thời gian dọn phòng giữa hai suất chiếu cùng phòng');

-- Mật khẩu đã băm bằng PBKDF2 (xem ghi chú đầu file)
INSERT INTO dbo.Users (Username, PasswordHash, FullName, Phone, Role) VALUES
('admin',
 '65536:HhdNeHbBdPWehoSD7HeKgA==:mKrTbKkFW+JuDpDYQrSLsJzI9ihTTnvwFCLNDpygzvE=',
 N'Quản trị viên', '0901234567', 'ADMIN'),
('khachhang1',
 '65536:atK3cbh6wOzWRDvkdstz/g==:KswO4jVKmTTLFAH8eWP+zlQlnIMAXKrw0YjhfsLCd40=',
 N'Nguyễn Văn A', '0987654321', 'CUSTOMER');

INSERT INTO dbo.Movies (Title, Genre, Duration, Director, Description) VALUES
(N'Mai',                      N'Tâm lý, Tình cảm',                131, N'Trấn Thành',        N'Câu chuyện về cuộc đời của Mai.'),
(N'Dune: Hành Tinh Cát 2',    N'Khoa học viễn tưởng, Hành động', 166, N'Denis Villeneuve',  N'Hành trình báo thù của Paul Atreides.'),
(N'Exhuma: Quật Mộ Trùng Ma', N'Kinh dị, Bí ẩn',                  134, N'Jang Jae-hyun',     N'Những hiện tượng kỳ bí khi di dời ngôi mộ cổ.');

INSERT INTO dbo.Rooms (RoomName) VALUES (N'Phòng 01'), (N'Phòng 02');

-- Mỗi phòng 20 ghế: hàng A, B thường; hàng C, D VIP (phụ thu 15.000 đ)
INSERT INTO dbo.Seats (RoomID, SeatNumber, SeatType, Surcharge)
SELECT rm.RoomID,
       rw.RowLabel + CAST(nm.Num AS VARCHAR(2)),
       CASE WHEN rw.RowLabel IN ('C', 'D') THEN 'VIP' ELSE 'STANDARD' END,
       CASE WHEN rw.RowLabel IN ('C', 'D') THEN 15000 ELSE 0 END
FROM dbo.Rooms AS rm
CROSS JOIN (VALUES ('A'), ('B'), ('C'), ('D')) AS rw(RowLabel)
CROSS JOIN (VALUES (1), (2), (3), (4), (5))    AS nm(Num);
GO

-- Suất chiếu tính theo ngày chạy script (luôn ở tương lai)
DECLARE @Base DATETIME = DATEADD(DAY, 1, CAST(CAST(GETDATE() AS DATE) AS DATETIME));

INSERT INTO dbo.Showtimes (MovieID, RoomID, StartTime, EndTime, BasePrice)
SELECT v.MovieID, v.RoomID, v.StartTime,
       DATEADD(MINUTE, m.Duration, v.StartTime),
       v.BasePrice
FROM (VALUES
        (1, 1, DATEADD(HOUR, 19, @Base),                  75000),   -- Mai, phòng 01
        (2, 1, DATEADD(HOUR, 22, @Base),                  85000),   -- Dune, phòng 01
        (3, 2, DATEADD(HOUR, 20, @Base),                  80000),   -- Exhuma, phòng 02
        (1, 2, DATEADD(HOUR, 18, DATEADD(DAY, 1, @Base)), 75000)    -- Mai, phòng 02, hôm sau
     ) AS v(MovieID, RoomID, StartTime, BasePrice)
JOIN dbo.Movies AS m ON m.MovieID = v.MovieID;
GO

-- Vé mẫu: khachhang1 đã thanh toán ghế C2, C3 phòng 01 ở suất đầu tiên
DECLARE @CustomerID INT = (SELECT UserID FROM dbo.Users WHERE Username = N'khachhang1');
DECLARE @ShowtimeID INT = (SELECT TOP 1 ShowtimeID FROM dbo.Showtimes
                           WHERE MovieID = 1 AND RoomID = 1 ORDER BY StartTime);
DECLARE @TicketID   INT;

INSERT INTO dbo.Tickets (TicketCode, UserID, ShowtimeID, Status, TotalAmount, ConfirmedAt)
VALUES (N'MBK-SAMPLE-0001', @CustomerID, @ShowtimeID, 'CONFIRMED', 180000, GETDATE());
SET @TicketID = SCOPE_IDENTITY();

INSERT INTO dbo.TicketDetails (TicketID, ShowtimeID, SeatID, Price, IsOccupied)
SELECT @TicketID, @ShowtimeID, s.SeatID, 90000, 1
FROM dbo.Seats AS s
WHERE s.RoomID = 1 AND s.SeatNumber IN ('C2', 'C3');

INSERT INTO dbo.Payments (TicketID, Method, Amount, Status, PaidAt)
VALUES (@TicketID, 'CARD', 180000, 'SUCCESS', GETDATE());
GO

PRINT N'Tạo database MovieBookingDB thành công.';
>>>>>>> 4aa14dbf31c521ae67018fc566484b676a4fa79e
GO