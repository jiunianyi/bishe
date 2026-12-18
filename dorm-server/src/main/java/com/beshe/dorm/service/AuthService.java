package com.beshe.dorm.service;

import java.util.Map;

public interface AuthService {

    Map<String, Object> login(String username, String password);

    Map<String, Object> info();

    void changePassword(String oldPassword, String newPassword);
}
