package com.ehub.service.email;

import com.ehub.dto.support.SupportRequestInput;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.service.settings.AppSettingsService;
import com.ehub.service.payment.CommerceEmail;
import com.ehub.service.support.SupportRequestSubmitted;
import com.ehub.service.user.PasswordResetService;
import com.ehub.service.user.UserRegistered;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.HtmlUtils;

@Service
@Slf4j
public class AccountEmailService {
    private final ObjectProvider<JavaMailSender> senders;
    private final String from;
    private final String supportTo;
    private final String frontendUrl;
    private final AppSettingsService settings;

    public AccountEmailService(ObjectProvider<JavaMailSender> senders, AppSettingsService settings,
                               @Value("${app.mail.from:}") String from,
                               @Value("${app.mail.support-to:}") String supportTo,
                               @Value("${app.frontend-url}") String frontendUrl) {
        this.senders = senders;
        this.settings = settings;
        this.from = from;
        this.supportTo = supportTo;
        this.frontendUrl = frontendUrl;
    }

    public void sendVerification(String email, String token) {
        String link = UriComponentsBuilder.fromUriString(frontendUrl)
                .pathSegment("login").fragment("verify=" + token).build().toUriString();
        JavaMailSender sender = requireSender(email);
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper mail = new MimeMessageHelper(message, true, "UTF-8");
            mail.setFrom(from);
            mail.setTo(email);
            mail.setSubject("Xác nhận email E-HUB");
            mail.setText("""
                    Xác nhận email E-HUB rồi đăng nhập: %s

                    Yêu cầu có hiệu lực trong 24 giờ. Chỉ xác nhận nếu bạn vừa đăng ký hoặc yêu cầu đổi email.
                    """.formatted(link), """
                    <div style="font:16px Arial,sans-serif;color:#182741;line-height:1.6">
                      <h1 style="font-size:24px">Xác nhận email E-HUB</h1>
                      <p>Bấm nút bên dưới để xác nhận email rồi đăng nhập vào E-HUB.</p>
                      <p><a href="%s" style="display:inline-block;padding:12px 20px;
                          background:#1646a0;color:#fff;border-radius:8px;text-decoration:none;font-weight:bold">
                        Xác nhận email</a></p>
                      <p>Yêu cầu có hiệu lực trong 24 giờ. Chỉ xác nhận nếu bạn vừa đăng ký hoặc yêu cầu đổi email.</p>
                    </div>
                    """.formatted(HtmlUtils.htmlEscape(link)));
            sender.send(message);
        } catch (MailException | MessagingException exception) {
            throw emailUnavailable(exception);
        }
    }

    @TransactionalEventListener
    public void sendSupport(SupportRequestSubmitted event) {
        SupportRequestInput input = event.request();
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(supportTo);
        mail.setReplyTo(input.email());
        mail.setSubject("E-HUB | Yêu cầu hỗ trợ");
        mail.setText("Họ tên: %s%nEmail: %s%nChủ đề: %s%n%n%s"
                .formatted(input.name(), input.email(), input.topic(), input.message()));
        sendOptional(mail);
    }

    @TransactionalEventListener
    public void sendPasswordReset(PasswordResetService.EmailRequested event) {
        String link = UriComponentsBuilder.fromUriString(frontendUrl)
                .pathSegment("reset-password").fragment(event.token()).build().toUriString();
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(event.email());
        mail.setSubject("Đặt lại mật khẩu E-HUB");
        mail.setText("""
                Dùng liên kết dưới đây để đặt mật khẩu mới cho tài khoản E-HUB:

                %s

                Liên kết có hiệu lực trong %d phút và chỉ dùng một lần.
                Nếu bạn không yêu cầu đặt lại mật khẩu, hãy bỏ qua email này.
                """.formatted(link, event.expiresInMinutes()));
        sendOptional(mail);
    }

    @TransactionalEventListener
    public void sendWelcome(UserRegistered event) {
        try {
            if (!settings.get().welcomeEmail()) return;
        } catch (DataAccessException exception) {
            log.warn("Không đọc được cấu hình email chào mừng");
            return;
        }
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(event.email());
        mail.setSubject("Chào mừng bạn đến với E-HUB Tech Academy");
        mail.setText("""
                Chào %s,

                Tài khoản E-HUB của bạn đã được xác thực. Bạn có thể đăng nhập và bắt đầu học.

                Đội ngũ E-HUB Tech Academy
                """.formatted(event.displayName()));
        sendOptional(mail);
    }

    @TransactionalEventListener
    public void sendCommerceUpdate(CommerceEmail event) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(event.recipient());
        mail.setSubject(event.subject());
        mail.setText(event.message());
        sendOptional(mail);
    }

    private void sendOptional(SimpleMailMessage mail) {
        try {
            send(mail);
        } catch (BaseException exception) {
            log.warn("Không gửi được email nền của E-HUB, code={}", exception.getErrorCode().getCode());
        }
    }

    private void send(SimpleMailMessage mail) {
        String[] recipients = mail.getTo();
        if (recipients == null || recipients.length == 0 || recipients[0] == null) {
            throw emailUnavailable(new IllegalStateException("Email recipient is missing"));
        }
        JavaMailSender sender = requireSender(recipients[0]);
        mail.setFrom(from);
        try {
            sender.send(mail);
        } catch (MailException exception) {
            throw emailUnavailable(exception);
        }
    }

    private JavaMailSender requireSender(String recipient) {
        JavaMailSender sender = senders.getIfAvailable();
        if (sender == null || from.isBlank() || recipient.isBlank()) {
            throw new BaseException(ErrorCode.EMAIL_SERVICE_UNAVAILABLE);
        }
        return sender;
    }

    private BaseException emailUnavailable(Exception exception) {
        log.warn("Không gửi được email E-HUB ({})", exception.getClass().getSimpleName());
        return new BaseException(ErrorCode.EMAIL_SERVICE_UNAVAILABLE);
    }
}
