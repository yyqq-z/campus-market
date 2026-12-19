package com.campusmarket.controller;

import com.campusmarket.common.Result;
import com.campusmarket.dto.LoginDTO;
import com.campusmarket.dto.RegisterDTO;
import com.campusmarket.dto.UpdateProfileDTO;
import com.campusmarket.security.PublicApi;
import com.campusmarket.service.UserService;
import com.campusmarket.vo.LoginVO;
import com.campusmarket.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "用户模块", description = "注册/登录/个人信息")
public class UserController {

    private final UserService userService;

    @PublicApi
    @PostMapping("/register")
    @Operation(summary = "注册")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success(userService.register(dto));
    }

    @PublicApi
    @PostMapping("/login")
    @Operation(summary = "登录, 返回 JWT")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(userService.login(dto));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前登录用户信息")
    public Result<UserVO> me() {
        return Result.success(userService.getCurrentUser());
    }

    @PutMapping("/profile")
    @Operation(summary = "修改个人资料")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        return Result.success(userService.updateProfile(dto));
    }
}
