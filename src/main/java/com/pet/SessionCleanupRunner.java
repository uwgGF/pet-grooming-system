package com.pet;

import com.pet.support.TokenStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 启动时清理过期会话
 *
 * 会话存库的好处是重启不掉线，代价是过期记录会堆积；
 * 这里在启动时扫一次，配合 resolve 时的惰性删除，表不会无限变大。
 */
@Component
@Order(3)
public class SessionCleanupRunner implements ApplicationRunner {

    private final TokenStore tokenStore;

    public SessionCleanupRunner(TokenStore tokenStore) {
        this.tokenStore = tokenStore;
    }

    @Override
    public void run(ApplicationArguments args) {
        int removed = tokenStore.purgeExpired();
        System.out.println("[会话] 清理过期 token " + removed + " 条，当前在线 " + tokenStore.countActive() + " 个");
    }
}
