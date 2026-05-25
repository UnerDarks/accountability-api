package com.domanitech.accountability.modules.identity.user.request;

public record UserRequest (
  String username,
  String email,
  String password,
  String phone
) {}
