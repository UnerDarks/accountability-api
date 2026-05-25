package com.domanitech.accountability.modules.identity.authentication.service;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.base.BusinessException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import dev.samstevens.totp.code.*;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;

/**
 * Serviço responsável pelo gerenciamento da autenticação de dois fatores (TOTP/OTP) dos usuários,
 * incluindo configuração inicial, confirmação e verificação de códigos gerados por aplicativos autenticadores.
 */
@Service
@RequiredArgsConstructor
public class TotpService {

    private static final String APP_ISSUER = "Sistema de Prestação de Contas";

    private final UserRepository userRepository;

    // ── Generate a new secret and QR code URI (does NOT enable TOTP yet) ────

    /**
     * Gera um novo segredo TOTP e o QR code correspondente para o usuário informado.
     * O segredo é persistido, mas o TOTP permanece desabilitado até que o usuário confirme
     * com um código válido via {@link #confirmTotp(String, String)}.
     *
     * @param email e-mail do usuário que está configurando o TOTP
     * @return {@link TotpSetupResult} contendo o segredo gerado e o URI do QR code em Base64
     * @throws NotFoundException se nenhum usuário for encontrado com o e-mail informado
     */
    @Transactional
    public TotpSetupResult setupTotp(String email) {
        UserEntity user = findUser(email);

        SecretGenerator secretGenerator = new DefaultSecretGenerator(32);
        String secret = secretGenerator.generate();

        // Save secret (not yet enabled — user must confirm with a valid code first)
        user.setTotpSecret(secret);
        user.setTotpEnabled(false);
        userRepository.save(user);

        String qrCodeUri = buildQrCodeUri(secret, email);
        return new TotpSetupResult(secret, qrCodeUri);
    }

    // ── Confirm setup: verify code + enable TOTP ─────────────────────────────

    /**
     * Confirma a configuração do TOTP verificando o primeiro código fornecido pelo usuário.
     * Após a confirmação bem-sucedida, o TOTP é habilitado para o usuário.
     *
     * @param email e-mail do usuário que está confirmando o TOTP
     * @param code  código OTP de 6 dígitos gerado pelo aplicativo autenticador
     * @throws NotFoundException  se nenhum usuário for encontrado com o e-mail informado
     * @throws BusinessException  se o TOTP não tiver sido configurado ou se o código for inválido
     */
    @Transactional
    public void confirmTotp(String email, String code) {
        UserEntity user = findUser(email);

        if (user.getTotpSecret() == null) {
            throw new BusinessException("TOTP não foi configurado. Execute o setup primeiro.");
        }

        if (!isValidCode(user.getTotpSecret(), code)) {
            throw new BusinessException("Código OTP inválido ou expirado.");
        }

        user.setTotpEnabled(true);
        userRepository.save(user);
    }

    // ── Verify a code for an already-enabled user ─────────────────────────────

    /**
     * Verifica um código TOTP para um usuário que já possui o TOTP habilitado.
     * Utilizado no fluxo de elevação de privilégios (autenticação administrativa).
     *
     * @param email e-mail do usuário a ser verificado
     * @param code  código OTP de 6 dígitos gerado pelo aplicativo autenticador
     * @throws NotFoundException se nenhum usuário for encontrado com o e-mail informado
     * @throws BusinessException se o TOTP não estiver habilitado ou se o código for inválido
     */
    public void verifyTotp(String email, String code) {
        UserEntity user = findUser(email);

        if (!user.isTotpEnabled() || user.getTotpSecret() == null) {
            throw new BusinessException("OTP não está habilitado para este usuário.");
        }

        if (!isValidCode(user.getTotpSecret(), code)) {
            throw new BusinessException("Código OTP inválido ou expirado.");
        }
    }

    // ── Status check ──────────────────────────────────────────────────────────

    /**
     * Verifica se o TOTP está habilitado para o usuário informado.
     *
     * @param email e-mail do usuário
     * @return {@code true} se o TOTP estiver habilitado; {@code false} caso contrário
     * @throws NotFoundException se nenhum usuário for encontrado com o e-mail informado
     */
    public boolean isTotpEnabled(String email) {
        UserEntity user = findUser(email);
        return user.isTotpEnabled();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean isValidCode(String secret, String code) {
        TimeProvider timeProvider = new SystemTimeProvider();
        CodeGenerator codeGenerator = new DefaultCodeGenerator(HashingAlgorithm.SHA1, 6);
        DefaultCodeVerifier verifier = new DefaultCodeVerifier(codeGenerator, timeProvider);
        verifier.setAllowedTimePeriodDiscrepancy(1); // tolerância de ±30s
        return verifier.isValidCode(secret, code);
    }

    private String buildQrCodeUri(String secret, String email) {
        try {
            QrData qrData = new QrData.Builder()
                    .label(email)
                    .secret(secret)
                    .issuer(APP_ISSUER)
                    .algorithm(HashingAlgorithm.SHA1)
                    .digits(6)
                    .period(30)
                    .build();

            QrGenerator generator = new ZxingPngQrGenerator();
            byte[] imageData = generator.generate(qrData);
            String mimeType = generator.getImageMimeType();
            return "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(imageData);
        } catch (QrGenerationException e) {
            throw new BusinessException("Erro ao gerar QR code.");
        }
    }

    private UserEntity findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    // ── Result record ─────────────────────────────────────────────────────────

    public record TotpSetupResult(String secret, String qrCodeUri) {}
}
