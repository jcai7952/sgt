package com.sgt.user.controller;

import com.sgt.common.entity.User;
import com.sgt.common.mapper.UserMapper;
import com.sgt.common.vo.Result;
import com.sgt.user.service.UserService;
import com.sgt.user.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserMapper userMapper;
    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder;

    /**
     * 注册
     * POST /api/user/register
     */
    @PostMapping("/register")
    public Result<Map<String, String>> register(@RequestBody RegisterReq req) {
        if (userMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                        .eq(User::getUsername, req.username)) != null) {
            return Result.error("用户名已存在");
        }

        User user = new User();
        user.setUsername(req.username);
        user.setPassword(encoder.encode(req.password));
        user.setEmail(req.email);
        user.setPhone(req.phone);
        user.setNickname(req.nickname != null ? req.nickname : req.username);
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        data.put("username", user.getUsername());
        return Result.ok(data);
    }

    /**
     * 登录
     * POST /api/user/login
     */
    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody LoginReq req) {
        User user = userMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                        .eq(User::getUsername, req.username));
        if (user == null) {
            return Result.error("用户不存在");
        }
        if (user.getStatus() == 0) {
            return Result.error("账号已被禁用");
        }
        if (!encoder.matches(req.password, user.getPassword())) {
            return Result.error("密码错误");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        data.put("username", user.getUsername());
        data.put("role", user.getRole());
        data.put("avatar", user.getAvatar());
        return Result.ok(data);
    }

    /**
     * 获取当前用户信息
     * GET /api/user/info
     */
    @GetMapping("/info")
    public Result<User> info(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        Long userId = jwtUtil.getUserId(token);
        User user = userMapper.selectById(userId);
        user.setPassword(null); // 不返回密码
        return Result.ok(user);
    }

    // ========== 管理员接口 ==========

    /**
     * 用户列表（管理员）
     * GET /api/user/list
     */
    @GetMapping("/list")
    public Result<List<User>> list() {
        List<User> users = userMapper.selectList(null);
        users.forEach(u -> u.setPassword(null));
        return Result.ok(users);
    }

    /**
     * 更新用户状态（启用/禁用）
     * PUT /api/user/{id}/status
     */
    @PutMapping("/{id}/status")
    public Result<String> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setStatus(body.get("status"));
        userMapper.updateById(user);
        return Result.ok("ok");
    }

    /**
     * 更新用户角色
     * PUT /api/user/{id}/role
     */
    @PutMapping("/{id}/role")
    public Result<String> updateRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setRole(body.get("role"));
        userMapper.updateById(user);
        return Result.ok("ok");
    }

    // ========== 内部 DTO ==========

    public static class RegisterReq {
        public String username;
        public String password;
        public String email;
        public String phone;
        public String nickname;
    }

    public static class LoginReq {
        public String username;
        public String password;
    }
}
