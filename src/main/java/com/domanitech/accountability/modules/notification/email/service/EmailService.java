package com.domanitech.accountability.modules.notification.email.service;

import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestApprovedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestCreatedEvent;
import com.domanitech.accountability.infrastructure.messaging.event.AccessRequestRejectedEvent;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Serviço responsável pelo envio de e-mails transacionais HTML do sistema Accountability.
 * Cobre eventos de solicitação de acesso, aprovação/rejeição de prestações de contas
 * e notificações de chamados de suporte.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@domanitech.com}")
    private String from;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    // ─── Access request events ────────────────────────────────────────────────

    /**
     * Envia e-mail de confirmação ao solicitante informando que sua solicitação de acesso foi recebida.
     *
     * @param event evento com os dados da solicitação criada
     */
    public void sendAccessRequestReceived(AccessRequestCreatedEvent event) {
        sendHtml(
            event.email(),
            "Solicitação de acesso recebida — Accountability",
            buildHtml(
                "Solicitação recebida!",
                "Recebemos sua solicitação de acesso ao sistema Accountability.",
                "Olá, <strong>" + event.username() + "</strong>!",
                "<p>Recebemos sua solicitação de acesso ao sistema <strong>Accountability</strong>.</p>" +
                "<p>Nossa equipe foi notificada e realizará a análise em breve.</p>" +
                "<p>Assim que houver uma atualização, você será informado por este e-mail.</p>",
                null, null
            )
        );
    }

    /**
     * Envia e-mail com o link de configuração de senha ao usuário cuja solicitação de acesso foi aprovada.
     * O link é válido por 48 horas e redireciona para a página de definição de senha no frontend.
     *
     * @param event evento com os dados da aprovação, incluindo o token de setup
     */
    public void sendPasswordSetupLink(AccessRequestApprovedEvent event) {
        String setupLink = frontendUrl + "/auth/setup-password?token=" + event.setupToken();
        sendHtml(
            event.email(),
            "Seu acesso foi aprovado — defina sua senha",
            buildHtml(
                "Acesso aprovado!",
                "Sua solicitação foi aprovada. Defina sua senha para entrar.",
                "Olá, <strong>" + event.username() + "</strong>!",
                "<p>Sua solicitação de acesso ao sistema <strong>Accountability</strong> foi <strong>aprovada</strong>!</p>" +
                "<p>Clique no botão abaixo para definir sua senha e acessar o sistema:</p>" +
                "<p style=\"color:#6b7280;font-size:13px;\">Este link é válido por <strong>48 horas</strong>.</p>",
                "Definir minha senha",
                setupLink
            )
        );
    }

    /**
     * Envia e-mail informando ao solicitante que sua solicitação de acesso não foi aprovada.
     * Inclui o motivo da rejeição quando disponível.
     *
     * @param event evento com os dados da rejeição, incluindo motivo opcional
     */
    public void sendAccessRejected(AccessRequestRejectedEvent event) {
        String motivo = (event.reason() != null && !event.reason().isBlank())
            ? "<p><strong>Motivo:</strong> " + event.reason() + "</p>"
            : "";
        sendHtml(
            event.email(),
            "Atualização sobre sua solicitação de acesso",
            buildHtml(
                "Solicitação não aprovada",
                "Infelizmente sua solicitação não foi aprovada neste momento.",
                "Olá, <strong>" + event.username() + "</strong>",
                "<p>Infelizmente sua solicitação de acesso ao sistema <strong>Accountability</strong> não foi aprovada.</p>" +
                motivo +
                "<p>Se acredita que houve um engano, entre em contato com nossa equipe.</p>",
                "Fale conosco",
                "mailto:ti@domanitech.com"
            )
        );
    }

    // ─── Accountability events ────────────────────────────────────────────────

    /**
     * Envia e-mail notificando o usuário que sua prestação de contas foi aprovada.
     *
     * @param toEmail  e-mail do destinatário
     * @param username nome de exibição do usuário
     * @param code     código da prestação de contas (ex.: "PC-2025-0001")
     * @param title    título da prestação de contas
     */
    public void sendAccountabilityApproved(String toEmail, String username,
                                            String code, String title) {
        sendHtml(
            toEmail,
            "Prestação aprovada — " + code,
            buildHtml(
                "Prestação aprovada!",
                "Sua prestação de contas " + code + " foi aprovada.",
                "Olá, <strong>" + username + "</strong>!",
                "<p>Sua prestação de contas <strong>" + code + " — " + title + "</strong> foi <strong>aprovada</strong>.</p>" +
                "<p>Acesse o sistema para visualizar os detalhes da aprovação.</p>",
                "Ver prestação",
                frontendUrl + "/app/accountability"
            )
        );
    }

    /**
     * Envia e-mail notificando o usuário que sua prestação de contas foi rejeitada e requer correções.
     * Inclui a observação do revisor quando disponível.
     *
     * @param toEmail  e-mail do destinatário
     * @param username nome de exibição do usuário
     * @param code     código da prestação de contas
     * @param title    título da prestação de contas
     * @param comment  observação do revisor (pode ser {@code null} ou vazio)
     */
    public void sendAccountabilityRejected(String toEmail, String username,
                                            String code, String title, String comment) {
        String commentHtml = (comment != null && !comment.isBlank())
            ? "<p><strong>Observação do revisor:</strong> " + comment + "</p>"
            : "";
        sendHtml(
            toEmail,
            "Prestação rejeitada — " + code,
            buildHtml(
                "Prestação rejeitada",
                "Sua prestação " + code + " precisa de correções.",
                "Olá, <strong>" + username + "</strong>!",
                "<p>Sua prestação de contas <strong>" + code + " — " + title + "</strong> foi <strong>rejeitada</strong> e precisará de correções.</p>" +
                commentHtml +
                "<p>Acesse o sistema para verificar as observações e reenviar.</p>",
                "Ver prestação",
                frontendUrl + "/app/accountability"
            )
        );
    }

    /**
     * Envia e-mail notificando o usuário que sua prestação de contas foi devolvida para ajustes.
     * Inclui a observação do revisor quando disponível.
     *
     * @param toEmail  e-mail do destinatário
     * @param username nome de exibição do usuário
     * @param code     código da prestação de contas
     * @param title    título da prestação de contas
     * @param comment  observação do revisor (pode ser {@code null} ou vazio)
     */
    public void sendAccountabilityReturned(String toEmail, String username,
                                            String code, String title, String comment) {
        String commentHtml = (comment != null && !comment.isBlank())
            ? "<p><strong>Observação:</strong> " + comment + "</p>"
            : "";
        sendHtml(
            toEmail,
            "Prestação devolvida para ajustes — " + code,
            buildHtml(
                "Prestação devolvida",
                "Sua prestação " + code + " foi devolvida para ajustes.",
                "Olá, <strong>" + username + "</strong>!",
                "<p>Sua prestação de contas <strong>" + code + " — " + title + "</strong> foi devolvida para <strong>ajustes</strong>.</p>" +
                commentHtml +
                "<p>Por favor, acesse o sistema, faça as correções necessárias e reenvie.</p>",
                "Ver prestação",
                frontendUrl + "/app/accountability"
            )
        );
    }

    // ─── Support ticket ───────────────────────────────────────────────────────

    /**
     * Envia e-mail notificando o usuário que há uma nova resposta no seu chamado de suporte.
     *
     * @param toEmail      e-mail do destinatário
     * @param username     nome de exibição do usuário
     * @param ticketTitle  título do chamado de suporte respondido
     */
    public void sendSupportTicketAnswered(String toEmail, String username, String ticketTitle) {
        sendHtml(
            toEmail,
            "Resposta no seu chamado — " + ticketTitle,
            buildHtml(
                "Seu chamado foi respondido!",
                "Há uma nova resposta no seu chamado: " + ticketTitle,
                "Olá, <strong>" + username + "</strong>!",
                "<p>Seu chamado de suporte <strong>" + ticketTitle + "</strong> recebeu uma nova resposta.</p>" +
                "<p>Acesse o sistema para visualizar a resposta e continuar a conversa.</p>",
                "Ver chamado",
                frontendUrl + "/app/help"
            )
        );
    }

    // ─── HTML builder ─────────────────────────────────────────────────────────

    private String buildHtml(String headerTitle, String preheader,
                              String greeting, String bodyHtml,
                              String buttonText, String buttonUrl) {
        String buttonSection = (buttonText != null && buttonUrl != null)
            ? "<div style=\"text-align:center;margin:32px 0;\">" +
              "<a href=\"" + buttonUrl + "\" " +
              "style=\"background-color:#0ea5e9;color:#ffffff;padding:12px 28px;" +
              "border-radius:8px;text-decoration:none;font-weight:600;" +
              "font-size:15px;display:inline-block;\">" +
              buttonText + "</a></div>"
            : "";

        return "<!DOCTYPE html><html lang=\"pt-BR\"><head>" +
            "<meta charset=\"UTF-8\"/>" +
            "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\"/>" +
            "<title>" + headerTitle + "</title>" +
            "<span style=\"display:none;max-height:0;overflow:hidden;\">" + preheader + "</span>" +
            "</head>" +
            "<body style=\"margin:0;padding:0;background-color:#f1f5f9;" +
            "font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;\">" +
            "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr>" +
            "<td align=\"center\" style=\"padding:40px 16px;\">" +
            "<table width=\"600\" cellpadding=\"0\" cellspacing=\"0\" " +
            "style=\"max-width:600px;background:#ffffff;border-radius:12px;" +
            "overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,0.08);\">" +

            // Header
            "<tr><td style=\"background:linear-gradient(135deg,#0ea5e9,#0369a1);" +
            "padding:32px 40px;text-align:center;\">" +
            "<h1 style=\"margin:0;color:#ffffff;font-size:22px;font-weight:700;\">Accountability</h1>" +
            "<p style=\"margin:4px 0 0;color:rgba(255,255,255,0.75);font-size:13px;\">Domanitech</p>" +
            "</td></tr>" +

            // Body
            "<tr><td style=\"padding:36px 40px;\">" +
            "<h2 style=\"margin:0 0 8px;font-size:20px;font-weight:700;color:#0f172a;\">" + headerTitle + "</h2>" +
            "<p style=\"margin:0 0 24px;font-size:15px;color:#475569;\">" + greeting + "</p>" +
            "<div style=\"font-size:15px;color:#334155;line-height:1.7;\">" + bodyHtml + "</div>" +
            buttonSection +
            "</td></tr>" +

            // Footer
            "<tr><td style=\"background:#f8fafc;padding:20px 40px;" +
            "border-top:1px solid #e2e8f0;text-align:center;\">" +
            "<p style=\"margin:0;font-size:12px;color:#94a3b8;\">" +
            "Este e-mail foi enviado automaticamente. Por favor, não responda.<br/>" +
            "&copy; 2025 Domanitech &middot; Accountability System</p>" +
            "</td></tr>" +

            "</table></td></tr></table></body></html>";
    }

    // ─── Send helper ──────────────────────────────────────────────────────────

    private void sendHtml(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("E-mail HTML enviado para {} | assunto: {}", to, subject);
        } catch (Exception ex) {
            log.error("Falha ao enviar e-mail para {} | assunto: {} | erro: {}",
                    to, subject, ex.getMessage());
        }
    }
}
