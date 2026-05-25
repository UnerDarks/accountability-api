package com.domanitech.accountability.modules.identity.authentication.service;

import com.domanitech.accountability.modules.identity.role.repository.RolePermissionRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * Implementação customizada de {@link UserDetailsService} que carrega os dados do usuário
 * a partir do banco de dados, incluindo suas roles dinâmicas e permissões granulares,
 * para uso pelo mecanismo de autenticação do Spring Security.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository           userRepository;
    private final UserRoleRepository       userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    /**
     * Carrega os detalhes do usuário pelo e-mail, populando as authorities com suas roles
     * (no formato {@code ROLE_<NOME>}) e permissões granulares (no formato {@code MODULO:RECURSO:ACAO}).
     *
     * @param email endereço de e-mail utilizado como identificador do usuário
     * @return {@link UserDetails} com credenciais e authorities do usuário
     * @throws UsernameNotFoundException se nenhum usuário for encontrado com o e-mail informado
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        UserEntity user = userRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + email));

        Set<GrantedAuthority> authorities = new HashSet<>();

        // Carrega roles dinâmicas e suas permissions
        userRoleRepository.findByUser_Id(user.getId()).forEach(userRole -> {
            String roleName = userRole.getRole().getName().toUpperCase().replace(" ", "_");

            // ROLE_ADMIN, ROLE_USER, ROLE_ANALISTA, etc.
            // Mantém compatibilidade com hasRole('ADMIN') e hasRole('USER')
            authorities.add(new SimpleGrantedAuthority("ROLE_" + roleName));

            // Permissions granulares: EXPENSE:ITEM:CREATE, etc.
            rolePermissionRepository.findByRole_Id(userRole.getRole().getId()).forEach(rp -> {
                String authority = rp.getPermission().getModule().toUpperCase()
                        + ":" + rp.getPermission().getResource().toUpperCase()
                        + ":" + rp.getPermission().getAction().toUpperCase();
                authorities.add(new SimpleGrantedAuthority(authority));
            });
        });

        return new User(user.getEmail(), user.getPassword(), authorities);
    }
}
