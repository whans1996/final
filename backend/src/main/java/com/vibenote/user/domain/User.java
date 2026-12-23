package com.vibenote.user.domain;

import com.vibenote.common.Level;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** users 행. Controller 응답으로 직접 내보내지 않는다 (DTO로 변환). */
public class User {

    public static final String ROLE_USER = "USER";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_WITHDRAWN = "WITHDRAWN";

    private Long id;
    private String email;
    private String passwordHash;
    private String nickname;
    private String bio;
    private Level level;
    // WP-8 H1 희망 직무 JobRole 코드. 없으면 null
    private String desiredJob;
    // WP-7 G8 하루 목표량(1~20, 기본 3)·P7 목표일(면접일, 없으면 null)
    private int dailyGoal = 3;
    private LocalDate targetDate;
    private String role;
    private String status;
    private LocalDateTime createdAt;
    // 가입 때만 쓴다 (WP-3 AC1). 조회 컬럼에는 없다
    private Long signupInviteId;
    private String termsVersion;
    private LocalDateTime termsAgreedAt;

    /** 가입 직후의 새 회원 (role USER, status ACTIVE). */
    public static User newMember(String email, String passwordHash, String nickname, Level level) {
        User user = new User();
        user.email = email;
        user.passwordHash = passwordHash;
        user.nickname = nickname;
        user.level = level;
        user.role = ROLE_USER;
        user.status = STATUS_ACTIVE;
        return user;
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equals(status);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public String getDesiredJob() {
        return desiredJob;
    }

    public void setDesiredJob(String desiredJob) {
        this.desiredJob = desiredJob;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getSignupInviteId() {
        return signupInviteId;
    }

    public void setSignupInviteId(Long signupInviteId) {
        this.signupInviteId = signupInviteId;
    }

    public String getTermsVersion() {
        return termsVersion;
    }

    public void setTermsVersion(String termsVersion) {
        this.termsVersion = termsVersion;
    }

    public LocalDateTime getTermsAgreedAt() {
        return termsAgreedAt;
    }

    public void setTermsAgreedAt(LocalDateTime termsAgreedAt) {
        this.termsAgreedAt = termsAgreedAt;
    }

    public int getDailyGoal() {
        return dailyGoal;
    }

    public void setDailyGoal(int dailyGoal) {
        this.dailyGoal = dailyGoal;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }
}
