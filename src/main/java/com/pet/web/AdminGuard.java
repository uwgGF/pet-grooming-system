package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.User;
import org.springframework.stereotype.Component;

/**
 * 管理员身份校验
 *
 * 手写版把这段判断复制在每个 /api/admin/* 处理器里（两套：GET 取查询参数、POST 取 body），
 * 现在收敛成一个组件，控制器只需一行调用。校验失败统一抛 403。
 */
@Component
public class AdminGuard {

    private final DataStore dataStore;

    public AdminGuard(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    public void ensureAdmin(Integer adminUserId) {
        if (adminUserId == null) {
            throw ApiException.forbidden("需要管理员权限");
        }
        User admin = dataStore.getUserById(adminUserId);
        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            throw ApiException.forbidden("需要管理员权限");
        }
    }
}
