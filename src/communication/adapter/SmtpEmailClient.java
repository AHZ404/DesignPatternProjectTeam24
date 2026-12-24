package communication.adapter;

/**
 * DESIGN PATTERN: Adapter (Adaptee). Simulated third-party SMTP email library with an incompatible API.
 * Expects (toAddress, header, htmlContent) and returns a status string starting with "OK".
 */
public class SmtpEmailClient {
    private final String smtpServer;

    public SmtpEmailClient(String smtpServer) {
        this.smtpServer = smtpServer;
    }

    public String dispatchMail(String toAddress, String header, String htmlContent) {
        if (toAddress == null || !toAddress.contains("@")) {
            return "ERR_INVALID_EMAIL: " + toAddress;
        }
        String logLine = "[SMTP " + smtpServer + "] To: " + toAddress
                + " | Subject: " + header + " | Body: " + htmlContent;
        System.out.println(logLine);
        return "OK: Email queued via " + smtpServer + " to " + toAddress;
    }
}
