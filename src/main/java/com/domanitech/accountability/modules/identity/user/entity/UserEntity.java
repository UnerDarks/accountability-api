package com.domanitech.accountability.modules.identity.user.entity;

import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "users")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserEntity extends AbstractBaseEntity {

    @Column(nullable = false, length = 100)
    private String username;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(length = 20)
    private String phone;

    @Column(name = "must_set_password", nullable = false)
    @Builder.Default
    private boolean mustSetPassword = false;

    @Column(name = "setup_token", unique = true)
    private String setupToken;

    @Column(name = "setup_token_expires_at")
    private Instant setupTokenExpiresAt;

    // Roles são gerenciados exclusivamente via user_roles (UserRoleEntity).
    // hasRole('ADMIN') funciona porque a role "ADMIN" na tabela roles
    // gera a authority "ROLE_ADMIN" no CustomUserDetailsService.

    @Column(name = "totp_secret")
    private String totpSecret;

    @Column(name = "totp_enabled", nullable = false)
    @Builder.Default
    private boolean totpEnabled = false;
}
