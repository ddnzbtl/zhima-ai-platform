package com.zhima.modules.community.dto;

import lombok.Data;

@Data
public class CommunityPageRequest {
    private int page = 1;
    private int size = 20;
    private String keyword;
    private String tag;
}
