package bank.adapters.db;

public record DatabaseConfig(
        String url,
        String user,
        String password
) {
    public static final String URL_VARIABLE = "BANK_DB_URL";
    public static final String USER_VARIABLE = "BANK_DB_USER";
    public static final String PASSWORD_VARIABLE = "BANK_DB_PASSWORD";

    private static final String DEFAULT_URL =
            "jdbc:postgresql://localhost:5432/bank";
    private static final String DEFAULT_USER = "bank";
    private static final String DEFAULT_PASSWORD = "bank";

    public static DatabaseConfig fromEnvironment() {
        return new DatabaseConfig(
                readVariable(URL_VARIABLE, DEFAULT_URL),
                readVariable(USER_VARIABLE, DEFAULT_USER),
                readVariable(PASSWORD_VARIABLE, DEFAULT_PASSWORD)
        );
    }

    private static String readVariable(String name, String defaultValue) {
        String value = System.getenv(name);

        return value == null || value.isBlank()
                ? defaultValue
                : value;
    }

    @Override
    public String toString() {
        return "DatabaseConfig[url=" + url + ", user=" + user + "]";
    }
}
