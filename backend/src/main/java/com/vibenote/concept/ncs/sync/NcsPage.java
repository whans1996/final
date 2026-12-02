package com.vibenote.concept.ncs.sync;

import java.util.List;

/**
 * NCS API 응답 한 쪽 (K-2a AC10).
 *
 * @param totalCount 거르기 전 전체 능력단위 수 ({@code response.body.root.info.totalCount})
 * @param items 이 쪽의 능력단위 (거르기 전)
 */
public record NcsPage(int totalCount, List<NcsApiItem> items) {

    public NcsPage {
        items = List.copyOf(items);
    }
}
