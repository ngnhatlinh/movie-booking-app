package view.admin;

/** Một lựa chọn trong JComboBox: nhãn hiển thị và giá trị thật. */
public final class Option<T> {
    private final String label;
    private final T value;

    public Option(String label, T value) {
        this.label = label;
        this.value = value;
    }

    public T getValue() {
        return value;
    }

    @Override
    public String toString() {
        return label;
    }
}
