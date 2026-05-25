package com.domanitech.accountability.config;

import com.domanitech.accountability.modules.identity.permission.entity.PermissionEntity;
import com.domanitech.accountability.modules.identity.permission.repository.PermissionRepository;
import com.domanitech.accountability.modules.identity.role.entity.RoleEntity;
import com.domanitech.accountability.modules.identity.role.entity.RolePermission;
import com.domanitech.accountability.modules.identity.role.entity.RolePermissionId;
import com.domanitech.accountability.modules.identity.role.repository.RolePermissionRepository;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds default Roles and Permissions on startup.
 * Idempotent — safe to run multiple times.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final PermissionRepository   permissionRepo;
    private final RoleRepository         roleRepo;
    private final RolePermissionRepository rolePermissionRepo;

    // ── All system permissions ────────────────────────────────────────────────
    private static final List<String[]> ALL_PERMISSIONS = List.of(
        // AUTH
        new String[]{"AUTH", "SESSION",        "LOGOUT"},
        new String[]{"AUTH", "PROFILE",        "READ"},
        new String[]{"AUTH", "REQUEST_ACCESS", "READ"},
        new String[]{"AUTH", "REQUEST_ACCESS", "APPROVE"},
        new String[]{"AUTH", "REQUEST_ACCESS", "REJECT"},
        new String[]{"AUTH", "TOTP",           "READ"},
        new String[]{"AUTH", "TOTP",           "MANAGE"},
        // IDENTITY — Profile
        new String[]{"IDENTITY", "PROFILE",         "READ"},
        new String[]{"IDENTITY", "PROFILE",         "UPDATE"},
        new String[]{"IDENTITY", "PROFILE",         "CHANGE_PASSWORD"},
        // IDENTITY — User
        new String[]{"IDENTITY", "USER",            "CREATE"},
        new String[]{"IDENTITY", "USER",            "READ"},
        new String[]{"IDENTITY", "USER",            "UPDATE"},
        new String[]{"IDENTITY", "USER",            "DELETE"},
        // IDENTITY — Role
        new String[]{"IDENTITY", "ROLE",            "CREATE"},
        new String[]{"IDENTITY", "ROLE",            "READ"},
        new String[]{"IDENTITY", "ROLE",            "UPDATE"},
        new String[]{"IDENTITY", "ROLE",            "DELETE"},
        // IDENTITY — Role ↔ Permission
        new String[]{"IDENTITY", "ROLE_PERMISSION", "READ"},
        new String[]{"IDENTITY", "ROLE_PERMISSION", "ASSIGN"},
        new String[]{"IDENTITY", "ROLE_PERMISSION", "REMOVE"},
        // IDENTITY — User ↔ Role
        new String[]{"IDENTITY", "USER_ROLE",       "READ"},
        new String[]{"IDENTITY", "USER_ROLE",       "ASSIGN"},
        new String[]{"IDENTITY", "USER_ROLE",       "REMOVE"},
        // IDENTITY — Permission
        new String[]{"IDENTITY", "PERMISSION",      "CREATE"},
        new String[]{"IDENTITY", "PERMISSION",      "READ"},
        new String[]{"IDENTITY", "PERMISSION",      "DELETE"},
        // DASHBOARD
        new String[]{"DASHBOARD", "OVERVIEW", "READ"},
        // AUDIT
        new String[]{"AUDIT", "LOG", "READ"},
        // EXPENSE
        new String[]{"EXPENSE", "ITEM",       "CREATE"},
        new String[]{"EXPENSE", "ITEM",       "READ"},
        new String[]{"EXPENSE", "ITEM",       "UPDATE"},
        new String[]{"EXPENSE", "ITEM",       "DELETE"},
        new String[]{"EXPENSE", "FOLDER",     "CREATE"},
        new String[]{"EXPENSE", "FOLDER",     "READ"},
        new String[]{"EXPENSE", "FOLDER",     "UPDATE"},
        new String[]{"EXPENSE", "FOLDER",     "DELETE"},
        new String[]{"EXPENSE", "ATTACHMENT", "UPLOAD"},
        new String[]{"EXPENSE", "ATTACHMENT", "READ"},
        new String[]{"EXPENSE", "ATTACHMENT", "DELETE"},
        new String[]{"EXPENSE", "CATEGORY",   "CREATE"},
        new String[]{"EXPENSE", "CATEGORY",   "READ"},
        new String[]{"EXPENSE", "CATEGORY",   "UPDATE"},
        new String[]{"EXPENSE", "CATEGORY",   "DELETE"},
        new String[]{"EXPENSE", "FLAG",       "CREATE"},
        new String[]{"EXPENSE", "FLAG",       "READ"},
        // ACCOUNTABILITY
        new String[]{"ACCOUNTABILITY", "CORE",          "CREATE"},
        new String[]{"ACCOUNTABILITY", "CORE",          "READ"},
        new String[]{"ACCOUNTABILITY", "CORE",          "UPDATE"},
        new String[]{"ACCOUNTABILITY", "CORE",          "DELETE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",      "UPLOAD"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",      "READ"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",      "DELETE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",      "ORGANIZE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT_FLAG", "CREATE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT_FLAG", "READ"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT_FLAG", "RESOLVE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT_FLAG", "IGNORE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT_FLAG", "DELETE"},
        new String[]{"ACCOUNTABILITY", "FOLDER",        "CREATE"},
        new String[]{"ACCOUNTABILITY", "FOLDER",        "READ"},
        new String[]{"ACCOUNTABILITY", "FOLDER",        "DELETE"},
        new String[]{"ACCOUNTABILITY", "RECONCILIATION","READ"},
        new String[]{"ACCOUNTABILITY", "RISK_SCORE",    "READ"},
        new String[]{"ACCOUNTABILITY", "SETTINGS",      "READ"},
        new String[]{"ACCOUNTABILITY", "SETTINGS",      "UPDATE"},
        // REVIEW
        new String[]{"REVIEW", "SESSION",              "READ"},
        new String[]{"REVIEW", "ACCOUNTABILITY",       "READ"},
        new String[]{"REVIEW", "ACCOUNTABILITY",       "START"},
        new String[]{"REVIEW", "ACCOUNTABILITY",       "APPROVE"},
        new String[]{"REVIEW", "ACCOUNTABILITY",       "REJECT"},
        new String[]{"REVIEW", "ACCOUNTABILITY",       "RETURN"},
        new String[]{"REVIEW", "ACCOUNTABILITY",       "COMPLETE"},
        new String[]{"REVIEW", "EXPENSE_ITEM",         "READ"},
        new String[]{"REVIEW", "EXPENSE_ITEM",         "APPROVE"},
        new String[]{"REVIEW", "EXPENSE_ITEM",         "REJECT"},
        new String[]{"REVIEW", "EXPENSE_ITEM",         "FLAG"},
        new String[]{"REVIEW", "EXPENSE_ITEM",         "REQUEST_INFO"},
        new String[]{"REVIEW", "NOTE",                 "CREATE"},
        new String[]{"REVIEW", "NOTE",                 "READ"},
        new String[]{"REVIEW", "NOTE",                 "DELETE"},
        new String[]{"REVIEW", "ACTION",               "READ"},
        new String[]{"REVIEW", "DOCUMENT_VERIFICATION","READ"},
        new String[]{"REVIEW", "DOCUMENT_VERIFICATION","VERIFY"},
        new String[]{"REVIEW", "DOCUMENT_VERIFICATION","UNVERIFY"},
        // SUPPORT
        new String[]{"SUPPORT", "TICKET",  "CREATE"},
        new String[]{"SUPPORT", "TICKET",  "READ"},
        new String[]{"SUPPORT", "TICKET",  "UPDATE"},
        new String[]{"SUPPORT", "TICKET",  "CLOSE"},
        new String[]{"SUPPORT", "TICKET",  "MANAGE"},
        new String[]{"SUPPORT", "MESSAGE", "SEND"},
        new String[]{"SUPPORT", "MESSAGE", "READ"},
        new String[]{"SUPPORT", "MESSAGE", "MANAGE"},
        new String[]{"SUPPORT", "ARTICLE", "CREATE"},
        new String[]{"SUPPORT", "ARTICLE", "READ"},
        new String[]{"SUPPORT", "ARTICLE", "UPDATE"},
        new String[]{"SUPPORT", "ARTICLE", "DELETE"},
        // PROJECT
        new String[]{"PROJECT", "CORE", "CREATE"},
        new String[]{"PROJECT", "CORE", "READ"},
        new String[]{"PROJECT", "CORE", "UPDATE"},
        new String[]{"PROJECT", "CORE", "DELETE"},
        // WORKFLOW
        new String[]{"WORKFLOW", "DEFINITION", "CREATE"},
        new String[]{"WORKFLOW", "DEFINITION", "READ"},
        new String[]{"WORKFLOW", "DEFINITION", "UPDATE"},
        new String[]{"WORKFLOW", "DEFINITION", "DEACTIVATE"},
        new String[]{"WORKFLOW", "INSTANCE",   "READ"},
        new String[]{"WORKFLOW", "INSTANCE",   "APPROVE"},
        new String[]{"WORKFLOW", "INSTANCE",   "REJECT"}
    );

    // Permissions a regular USER gets by default
    private static final List<String[]> USER_PERMISSIONS = List.of(
        new String[]{"AUTH",           "SESSION",      "LOGOUT"},
        new String[]{"AUTH",           "PROFILE",      "READ"},
        new String[]{"IDENTITY",       "PROFILE",      "READ"},
        new String[]{"IDENTITY",       "PROFILE",      "UPDATE"},
        new String[]{"IDENTITY",       "PROFILE",      "CHANGE_PASSWORD"},
        new String[]{"DASHBOARD",      "OVERVIEW",     "READ"},
        new String[]{"EXPENSE",        "ITEM",         "CREATE"},
        new String[]{"EXPENSE",        "ITEM",         "READ"},
        new String[]{"EXPENSE",        "ITEM",         "UPDATE"},
        new String[]{"EXPENSE",        "ITEM",         "DELETE"},
        new String[]{"EXPENSE",        "FOLDER",       "CREATE"},
        new String[]{"EXPENSE",        "FOLDER",       "READ"},
        new String[]{"EXPENSE",        "FOLDER",       "UPDATE"},
        new String[]{"EXPENSE",        "FOLDER",       "DELETE"},
        new String[]{"EXPENSE",        "ATTACHMENT",   "UPLOAD"},
        new String[]{"EXPENSE",        "ATTACHMENT",   "READ"},
        new String[]{"EXPENSE",        "ATTACHMENT",   "DELETE"},
        new String[]{"EXPENSE",        "CATEGORY",     "READ"},
        new String[]{"ACCOUNTABILITY", "CORE",         "CREATE"},
        new String[]{"ACCOUNTABILITY", "CORE",         "READ"},
        new String[]{"ACCOUNTABILITY", "CORE",         "UPDATE"},
        new String[]{"ACCOUNTABILITY", "CORE",         "DELETE"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",     "UPLOAD"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",     "READ"},
        new String[]{"ACCOUNTABILITY", "DOCUMENT",     "DELETE"},
        new String[]{"ACCOUNTABILITY", "FOLDER",       "CREATE"},
        new String[]{"ACCOUNTABILITY", "FOLDER",       "READ"},
        new String[]{"ACCOUNTABILITY", "FOLDER",       "DELETE"},
        new String[]{"ACCOUNTABILITY", "SETTINGS",     "READ"},
        new String[]{"ACCOUNTABILITY", "SETTINGS",     "UPDATE"},
        new String[]{"PROJECT",        "CORE",          "CREATE"},
        new String[]{"PROJECT",        "CORE",          "READ"},
        new String[]{"SUPPORT",        "TICKET",       "CREATE"},
        new String[]{"SUPPORT",        "TICKET",       "READ"},
        new String[]{"SUPPORT",        "TICKET",       "CLOSE"},
        new String[]{"SUPPORT",        "MESSAGE",      "SEND"},
        new String[]{"SUPPORT",        "MESSAGE",      "READ"},
        new String[]{"SUPPORT",        "ARTICLE",      "READ"}
    );

    @Override
    @Transactional
    public void run(String... args) {
        log.info("DataInitializer: seeding roles and permissions...");

        // 1. Seed all permissions
        for (String[] p : ALL_PERMISSIONS) {
            permissionRepo.findByModuleAndResourceAndAction(p[0], p[1], p[2])
                    .orElseGet(() -> permissionRepo.save(
                            PermissionEntity.builder()
                                    .module(p[0])
                                    .resource(p[1])
                                    .action(p[2])
                                    .build()
                    ));
        }

        // 2. Seed ADMIN role with ALL permissions
        RoleEntity adminRole = roleRepo.findByName("ADMIN")
                .orElseGet(() -> roleRepo.save(
                        RoleEntity.builder()
                                .name("ADMIN")
                                .description("Administrador — acesso total ao sistema")
                                .build()
                ));

        for (String[] p : ALL_PERMISSIONS) {
            permissionRepo.findByModuleAndResourceAndAction(p[0], p[1], p[2])
                    .ifPresent(perm -> {
                        if (!rolePermissionRepo.existsByRole_IdAndPermission_Id(adminRole.getId(), perm.getId())) {
                            rolePermissionRepo.save(
                                    RolePermission.builder()
                                            .id(new RolePermissionId(adminRole.getId(), perm.getId()))
                                            .role(adminRole)
                                            .permission(perm)
                                            .build()
                            );
                        }
                    });
        }

        // 3. Seed USER role with basic permissions
        RoleEntity userRole = roleRepo.findByName("USER")
                .orElseGet(() -> roleRepo.save(
                        RoleEntity.builder()
                                .name("USER")
                                .description("Usuário padrão — acesso às próprias prestações de contas")
                                .build()
                ));

        for (String[] p : USER_PERMISSIONS) {
            permissionRepo.findByModuleAndResourceAndAction(p[0], p[1], p[2])
                    .ifPresent(perm -> {
                        if (!rolePermissionRepo.existsByRole_IdAndPermission_Id(userRole.getId(), perm.getId())) {
                            rolePermissionRepo.save(
                                    RolePermission.builder()
                                            .id(new RolePermissionId(userRole.getId(), perm.getId()))
                                            .role(userRole)
                                            .permission(perm)
                                            .build()
                            );
                        }
                    });
        }

        log.info("DataInitializer: done. Roles: ADMIN (all permissions), USER ({} permissions).",
                USER_PERMISSIONS.size());
    }
}
