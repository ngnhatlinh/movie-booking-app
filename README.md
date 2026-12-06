# 🎬 MovieTicketBooking

## 1. Giới thiệu dự án

**MovieTicketBooking** là ứng dụng Desktop hỗ trợ quản lý và đặt vé xem phim, được xây dựng bằng ngôn ngữ lập trình Java, sử dụng Java Swing để thiết kế giao diện và Microsoft SQL Server để lưu trữ dữ liệu.

Dự án được xây dựng nhằm áp dụng kiến thức lập trình Java, lập trình hướng đối tượng, kết nối cơ sở dữ liệu và phát triển phần mềm Desktop Application.

Ứng dụng cung cấp các chức năng quản lý phim, phòng chiếu, ghế ngồi, suất chiếu, đặt vé và thống kê doanh thu.

### Mục tiêu

- Xây dựng ứng dụng Desktop bằng Java Swing.
- Kết nối và thao tác với cơ sở dữ liệu SQL Server.
- Áp dụng lập trình hướng đối tượng (OOP).
- Tổ chức source code theo các tầng DAO, Service, Model và View.
- Xây dựng hệ thống đăng nhập và phân quyền người dùng.
- Hỗ trợ quản lý thông tin phim và hoạt động đặt vé.

---

## 2. Công nghệ sử dụng

| Công nghệ | Mục đích |
|---|---|
| Java JDK 17 | Ngôn ngữ và môi trường phát triển |
| Java Swing | Xây dựng giao diện Desktop |
| JDBC | Kết nối Java với SQL Server |
| Microsoft SQL Server | Quản lý cơ sở dữ liệu |
| SQL Server Management Studio | Quản lý và thực thi câu lệnh SQL |
| Visual Studio Code | IDE phát triển chương trình |
| GitHub | Lưu trữ source code |

### Thư viện

Dự án sử dụng Microsoft SQL Server JDBC Driver để kết nối Java với SQL Server.

Thư viện được lưu trong thư mục:

```text
lib/
└── mssql-jdbc-12.8.1.jre11.jar
```

---

## 3. Yêu cầu hệ thống

Trước khi cài đặt và chạy chương trình, máy tính cần có:

| Thành phần | Yêu cầu |
|---|---|
| Hệ điều hành | Windows 10/11 |
| Java | JDK 17 |
| IDE | Visual Studio Code |
| Database | Microsoft SQL Server |
| Công cụ quản lý Database | SQL Server Management Studio |
| JDBC Driver | Microsoft SQL Server JDBC Driver |
| RAM | Khuyến nghị tối thiểu 4GB |

---

# 4. CÀI ĐẶT MÔI TRƯỜNG

## 4.1. Cài đặt Java JDK 17

Java JDK là môi trường cần thiết để biên dịch và chạy chương trình.

**Bước 1:** Truy cập một trong hai địa chỉ:

- Oracle JDK: https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html
- Eclipse Temurin: https://adoptium.net/

**Bước 2:** Chọn phiên bản:

- Version: 17.
- Operating System: Windows.
- Architecture: x64.
- Package: JDK.

**Bước 3:** Tải file cài đặt và tiến hành cài đặt.

**Bước 4:** Kiểm tra cài đặt.

Mở CMD và nhập:

```bash
java -version
```

Tiếp tục nhập:

```bash
javac -version
```

Đảm bảo cả hai lệnh đều hiển thị phiên bản Java 17.

---

## 4.2. Cài đặt Visual Studio Code

**Bước 1:** Truy cập:

https://code.visualstudio.com/

**Bước 2:** Tải phiên bản dành cho Windows.

**Bước 3:** Tiến hành cài đặt Visual Studio Code.

**Bước 4:** Mở VS Code.

**Bước 5:** Cài đặt Extension Pack for Java.

Thực hiện:

1. Chọn Extensions ở thanh công cụ bên trái.
2. Tìm kiếm `Extension Pack for Java`.
3. Chọn Extension do Microsoft phát hành.
4. Nhấn Install.

Extension này cung cấp các công cụ cần thiết để viết, biên dịch, chạy và gỡ lỗi chương trình Java.

---

## 4.3. Cài đặt Microsoft SQL Server

SQL Server được sử dụng để lưu trữ dữ liệu của hệ thống.

**Bước 1:** Truy cập:

https://www.microsoft.com/en-us/sql-server/sql-server-downloads

**Bước 2:** Tải Microsoft SQL Server Developer.

**Bước 3:** Chạy file cài đặt.

**Bước 4:** Tiến hành cài đặt SQL Server theo hướng dẫn.

**Bước 5:** Trong quá trình cài đặt, thiết lập tài khoản quản trị và phương thức xác thực phù hợp.

Các thông tin cần ghi nhớ:

- Server Name.
- Instance Name.
- Authentication Mode.
- Username.
- Password.

Dự án sử dụng kết nối TCP/IP qua cổng 1433 theo cấu hình hướng dẫn bên dưới.

---

## 4.4. Cài đặt SQL Server Management Studio (SSMS)

SSMS là công cụ dùng để quản lý Database và thực thi các câu lệnh SQL.

**Bước 1:** Truy cập:

https://learn.microsoft.com/en-us/ssms/install/install

**Bước 2:** Tải SSMS.

**Bước 3:** Tiến hành cài đặt.

**Bước 4:** Mở SQL Server Management Studio.

**Bước 5:** Kết nối đến SQL Server đã cài đặt.

Ví dụ cấu hình:

```text
Server Type: Database Engine
Server Name: localhost,1433
Authentication: SQL Server Authentication
Login: sa
Password: Mật khẩu SQL Server đã thiết lập
```

Lưu ý: `sa` là tài khoản ví dụ. Có thể sử dụng tài khoản SQL Server khác nếu tài khoản đó có đủ quyền truy cập Database.

---

# 5. TẢI VÀ MỞ SOURCE CODE

## 5.1. Tải source code

Clone repository của dự án về máy tính.

Mở Terminal tại thư mục muốn lưu project và thực hiện:

```bash
git clone <REPOSITORY_URL>
```

Sau khi tải hoàn tất, mở thư mục dự án:

```bash
cd movie-booking-app
```

Trong đó `<REPOSITORY_URL>` là địa chỉ repository GitHub của dự án.

## 5.2. Mở project bằng Visual Studio Code

1. Khởi động Visual Studio Code.
2. Chọn File.
3. Chọn Open Folder.
4. Chọn thư mục gốc `movie-booking-app`.
5. Nhấn Select Folder.

Đợi VS Code nhận diện và tải các thành phần Java của project.

**Lưu ý:** Cần mở thư mục gốc dự án, không chỉ mở riêng thư mục `src`.

---

# 6. CẤU TRÚC SOURCE CODE

Cấu trúc tổng quát của dự án:

```text
movie-booking-app/
│
├── .vscode/
│   └── launch.json
│
├── lib/
│   └── mssql-jdbc-12.8.1.jre11.jar
│
├── src/
│   ├── dao/
│   ├── db/
│   ├── model/
│   ├── service/
│   └── view/
│
├── database.sql
│
└── README.md
```

### Chức năng các thư mục

| Thư mục | Chức năng |
|---|---|
| dao | Truy vấn và thao tác với Database |
| db | Quản lý kết nối cơ sở dữ liệu |
| model | Các lớp đối tượng đại diện cho dữ liệu |
| service | Xử lý nghiệp vụ của ứng dụng |
| view | Xây dựng giao diện người dùng |
| lib | Chứa các thư viện bên ngoài |
| .vscode | Chứa cấu hình chạy project trong VS Code |

### Các file quan trọng

- `database.sql`: Script khởi tạo cơ sở dữ liệu.
- `mssql-jdbc-12.8.1.jre11.jar`: Thư viện kết nối Java với SQL Server.
- Các file Java trong `src`: Mã nguồn chính của ứng dụng.

---

# 7. CẤU HÌNH SQL SERVER TCP/IP PORT 1433

Dự án sử dụng JDBC để kết nối đến SQL Server thông qua giao thức TCP/IP.

Cổng kết nối được sử dụng:

```text
1433
```

## 7.1. Mở SQL Server Configuration Manager

Tìm kiếm trên Windows:

```text
SQL Server Configuration Manager
```

Mở ứng dụng.

## 7.2. Bật TCP/IP

Truy cập:

```text
SQL Server Network Configuration
    └── Protocols for MSSQLSERVER
```

Nếu sử dụng Instance có tên riêng, chọn đúng Instance tương ứng.

Tìm giao thức:

```text
TCP/IP
```

Nhấn chuột phải và chọn:

```text
Enable
```

## 7.3. Thiết lập cổng 1433

Nhấn chuột phải vào TCP/IP.

Chọn Properties.

Chuyển đến tab IP Addresses.

Tìm mục:

```text
IPAll
```

Thiết lập:

```text
TCP Dynamic Ports: Để trống
TCP Port: 1433
```

Nhấn Apply và OK.

## 7.4. Khởi động lại SQL Server

Truy cập mục:

```text
SQL Server Services
```

Tìm dịch vụ SQL Server tương ứng với Instance đang sử dụng.

Nhấn chuột phải và chọn Restart.

Sau khi khởi động lại, SQL Server sẽ sử dụng cấu hình TCP/IP vừa thiết lập.

---

# 8. KHỞI TẠO DATABASE

## 8.1. Mở file database.sql

Trong thư mục gốc của project có file:

```text
database.sql
```

File này chứa các câu lệnh SQL cần thiết để tạo cơ sở dữ liệu cho ứng dụng.

## 8.2. Thực thi script

Thực hiện lần lượt:

1. Mở SQL Server Management Studio.
2. Kết nối đến SQL Server.
3. Chọn File → Open → File.
4. Chọn file `database.sql` trong thư mục project.
5. Nhấn Execute hoặc phím F5.
6. Chờ quá trình thực thi hoàn tất.

Database được sử dụng trong dự án có tên:

```text
MovieBookingDB
```

## 8.3. Kiểm tra Database

Trong Object Explorer, mở:

```text
Databases
    └── MovieBookingDB
        └── Tables
```

Kiểm tra các bảng đã được tạo.

Có thể thực hiện câu lệnh:

```sql
USE MovieBookingDB;

SELECT name
FROM sys.tables;
```

Kiểm tra dữ liệu phim:

```sql
USE MovieBookingDB;

SELECT *
FROM Movie;
```

Sau khi hoàn thành, Database đã sẵn sàng để ứng dụng sử dụng.

**Lưu ý:** Chỉ thực hiện script khởi tạo trên Database mới. Không chạy lại tùy tiện trên Database đang chứa dữ liệu cần giữ lại.

---

# 9. CẤU HÌNH KẾT NỐI DATABASE TRONG JAVA

Sau khi tạo Database, cần thiết lập thông tin kết nối SQL Server trong source code.

## 9.1. Thông tin kết nối

Cấu hình JDBC URL sử dụng:

```text
jdbc:sqlserver://localhost:1433;databaseName=MovieBookingDB;encrypt=true;trustServerCertificate=true
```

Ý nghĩa:

| Thành phần | Ý nghĩa |
|---|---|
| localhost | Máy tính đang chạy SQL Server |
| 1433 | Cổng TCP/IP |
| MovieBookingDB | Tên Database |
| encrypt=true | Bật mã hóa kết nối |
| trustServerCertificate=true | Tin cậy chứng chỉ máy chủ trong môi trường phát triển |

## 9.2. Tài khoản kết nối

Ví dụ:

```text
Username: sa
Password: Mật khẩu SQL Server
```

Sử dụng tài khoản SQL Server đã được thiết lập trên máy tính.

Tài khoản này phải có quyền truy cập Database `MovieBookingDB`.

## 9.3. Cấu hình trên máy tính khác

Khi một thành viên tải project về máy riêng, cần kiểm tra thông tin kết nối SQL Server của máy đó.

Ví dụ:

| Thông tin | Máy A | Máy B |
|---|---|---|
| Server | localhost | localhost |
| Port | 1433 | 1433 |
| Database | MovieBookingDB | MovieBookingDB |
| Username | sa | movieuser |
| Password | Mật khẩu A | Mật khẩu B |

Nếu cả hai máy đều sử dụng cổng 1433 và cùng tên Database thì JDBC URL có thể giữ nguyên.

Tuy nhiên, Username và Password phải được cấu hình theo SQL Server của từng máy.

**Lưu ý:** Không sử dụng chung mật khẩu cá nhân hoặc đưa mật khẩu SQL Server lên repository công khai.

---

# 10. KIỂM TRA THƯ VIỆN JDBC

Project sử dụng Microsoft SQL Server JDBC Driver để thực hiện kết nối Database.

Kiểm tra thư mục:

```text
lib/
```

Đảm bảo có file:

```text
mssql-jdbc-12.8.1.jre11.jar
```

Kiểm tra cấu hình thư viện trong VS Code tại:

```text
.vscode/settings.json
```

Cấu hình tham chiếu thư viện có thể sử dụng:

```json
{
    "java.project.referencedLibraries": [
        "lib/**/*.jar"
    ]
}
```

Sau khi hoàn tất, VS Code có thể nhận diện thư viện JDBC và sử dụng trong chương trình Java.

---

# 11. KHỞI CHẠY CHƯƠNG TRÌNH

Sau khi hoàn thành toàn bộ các bước cài đặt, có thể chạy ứng dụng.

## 11.1. Kiểm tra trước khi chạy

Đảm bảo:

- Đã cài đặt JDK 17.
- Đã cài đặt Visual Studio Code.
- Đã cài Extension Pack for Java.
- Đã cài đặt SQL Server.
- Đã cài đặt SSMS.
- Đã tải source code.
- Đã thiết lập TCP/IP cổng 1433.
- Đã tạo Database MovieBookingDB.
- Đã cấu hình thông tin kết nối Database.
- Đã nhận diện thư viện JDBC.

## 11.2. Chạy ứng dụng

Mở source code trong Visual Studio Code.

Tìm file Java chứa phương thức:

```java
public static void main(String[] args)
```

Mở file và chọn:

```text
Run Java
```

hoặc sử dụng chức năng Run and Debug của VS Code.

Sau khi khởi chạy thành công, màn hình đăng nhập của ứng dụng sẽ xuất hiện.

## 11.3. Đăng nhập ứng dụng

Sử dụng tài khoản người dùng đã được thiết lập trong Database để đăng nhập.

Lưu ý:

Tài khoản đăng nhập ứng dụng khác với tài khoản kết nối SQL Server.

- Tài khoản SQL Server: Phục vụ kết nối Database.
- Tài khoản ứng dụng: Phục vụ đăng nhập và sử dụng phần mềm.

---

# 12. HOÀN TẤT CÀI ĐẶT

Sau khi thực hiện đầy đủ các bước trên, ứng dụng MovieTicketBooking đã sẵn sàng để sử dụng trên máy tính cá nhân.

Quy trình cài đặt tổng quát:

```text
Cài đặt JDK 17
       |
       v
Cài đặt Visual Studio Code
       |
       v
Cài Extension Pack for Java
       |
       v
Cài đặt SQL Server
       |
       v
Cài đặt SSMS
       |
       v
Tải source code
       |
       v
Mở project bằng VS Code
       |
       v
Cấu hình TCP/IP port 1433
       |
       v
Khởi tạo Database
       |
       v
Cấu hình JDBC Connection
       |
       v
Kiểm tra thư viện JDBC
       |
       v
Khởi chạy ứng dụng
       |
       v
       HOÀN TẤT
```

---

## 13. THÔNG TIN DỰ ÁN

| Nội dung | Thông tin |
|---|---|
| Tên dự án | MovieTicketBooking |
| Loại ứng dụng | Desktop Application |
| Ngôn ngữ lập trình | Java |
| Phiên bản Java | JDK 17 |
| Giao diện | Java Swing |
| Cơ sở dữ liệu | Microsoft SQL Server |
| Kết nối Database | JDBC |
| IDE | Visual Studio Code |
| Database | MovieBookingDB |

---

**MovieTicketBooking – Movie Ticket Booking System**

Dự án phục vụ mục đích học tập, thực hành lập trình Java và phát triển ứng dụng quản lý đặt vé xem phim.
