package com.yunshu.zhixue.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.crypto.ContactCryptoService;
import com.yunshu.zhixue.modules.identity.entity.AdminUser;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 仅开发环境启用的演示账号初始化。生产环境 app.seed.enabled=false。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class SeedDataInitializer implements ApplicationRunner {

    private final AdminUserMapper adminUserMapper;
    private final StudentMapper studentMapper;
    private final PasswordEncoder passwordEncoder;
    private final ContactCryptoService crypto;
    private final AppProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAdmin();
        seedStudent();
    }

    private void seedAdmin() {
        String account = properties.getSeed().getAdminAccount();
        String password = properties.getSeed().getAdminPassword();
        if (password == null || password.isBlank()) {
            log.warn("SEED_ADMIN_PASSWORD 未配置，跳过后台种子账号初始化");
            return;
        }
        Long count = adminUserMapper.selectCount(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getAccount, account));
        if (count != null && count > 0) {
            return;
        }
        AdminUser admin = new AdminUser();
        admin.setAccount(account);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setName("超级管理员");
        admin.setRole("super_admin");
        admin.setStatus("active");
        adminUserMapper.insert(admin);
        log.warn("DEV ONLY: seeded admin account={}", account);
    }

    private void seedStudent() {
        String phone = properties.getSeed().getStudentPhone();
        String phoneHash = crypto.hmac(phone);
        Long count = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getPhoneHash, phoneHash));
        if (count != null && count > 0) {
            return;
        }
        Student student = new Student();
        student.setPhoneEnc(crypto.encrypt(phone));
        student.setPhoneHash(phoneHash);
        student.setPasswordHash(passwordEncoder.encode(properties.getSeed().getStudentPassword()));
        student.setNickname("演示学员");
        student.setStatus("active");
        studentMapper.insert(student);
        log.warn("DEV ONLY: seeded student phone={} password={}", phone,
                properties.getSeed().getStudentPassword());
    }
}