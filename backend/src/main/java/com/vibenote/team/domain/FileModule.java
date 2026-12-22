package com.vibenote.team.domain;

/** 분석 파일 경로와 그 분석이 정한 모듈 (AX-1 {@code analysis_files.module_key}, #596 모듈 이름 통일). */
public class FileModule {
    private String path;
    private String moduleKey;

    public FileModule() {}

    public FileModule(String path, String moduleKey) {
        this.path = path;
        this.moduleKey = moduleKey;
    }

    public String getPath() {
        return path;
    }

    public String getModuleKey() {
        return moduleKey;
    }
}
