package com.study.esnotes.config;

import com.study.esnotes.auth.CurrentUser;
import com.study.esnotes.note.NoteInput;
import com.study.esnotes.note.NoteService;
import com.study.esnotes.sensitive.SensitiveService;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DemoDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private final JdbcClient jdbc;
    private final PasswordEncoder passwords;
    private final NoteService notes;
    private final SensitiveService sensitive;
    private final String demoPassword;

    /**
     * 创建首次启动的演示数据初始化器。
     *
     * @param jdbc 数据库客户端
     * @param passwords 密码哈希器
     * @param notes 笔记服务
     * @param sensitive 词库服务
     * @param demoPassword 通过环境变量传入的演示密码
     */
    public DemoDataInitializer(JdbcClient jdbc, PasswordEncoder passwords, NoteService notes,
                               SensitiveService sensitive, @Value("${app.demo-password}") String demoPassword) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.notes = notes;
        this.sensitive = sensitive;
        this.demoPassword = demoPassword;
    }

    /**
     * 在空表中创建演示账号、词语与笔记，不重置已有数据。
     *
     * @param args 启动参数
     */
    @Override
    public void run(ApplicationArguments args) {
        if (demoPassword.length() < 8) {
            throw new IllegalStateException("DEMO_PASSWORD 至少需要 8 个字符");
        }
        boolean firstRun = jdbc.sql("SELECT COUNT(*) FROM app_user").query(Long.class).single() == 0;
        var accounts = Map.of("admin", List.of("词库管理员", "ADMIN"),
                "alice", List.of("山野记录员", "USER"), "bob", List.of("城市漫游者", "USER"));
        for (var account : accounts.entrySet()) {
            long count = jdbc.sql("SELECT COUNT(*) FROM app_user WHERE username=:username")
                    .param("username", account.getKey()).query(Long.class).single();
            if (count == 0) {
                jdbc.sql("INSERT INTO app_user(username,password_hash,nickname,role) VALUES(:username,:password,:nickname,:role)")
                        .param("username", account.getKey()).param("password", passwords.encode(demoPassword))
                        .param("nickname", account.getValue().get(0)).param("role", account.getValue().get(1)).update();
            }
        }
        if (firstRun) {
            jdbc.sql("INSERT INTO sensitive_word(word,kind,category,enabled,updated_at) VALUES('测试禁用词','BLOCK','演示',TRUE,:now)")
                    .param("now", Timestamp.from(Instant.now())).update();
        }
        sensitive.reload();
        if (firstRun) {
            CurrentUser alice = jdbc.sql("SELECT id,username,nickname,role FROM app_user WHERE username='alice'")
                    .query(CurrentUser.class).single();
            var first = notes.create(alice, new NoteInput("杭州周末徒步：把时间交给山野",
                    "清晨从九溪出发，沿着茶园慢慢走。带一瓶水、一双舒服的鞋，给自己留出半天不用赶路的时间。\n\n沿途有树影、溪水和可以停下来发呆的小路。",
                    "户外", List.of("杭州", "徒步", "周末"), ""));
            notes.publish(first.id(), alice);
            var second = notes.create(alice, new NoteInput("城市散步，发现街角的一杯咖啡",
                    "把地图收起来，顺着老街走一走。今天找到一家安静的咖啡店，窗边正好有阳光。",
                    "生活", List.of("咖啡", "城市漫步"), ""));
            notes.publish(second.id(), alice);
        }
        log.info("演示数据检查完成；账号 admin/alice/bob，已有数据和密码保持不变");
    }
}
