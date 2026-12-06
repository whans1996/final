package com.vibenote.post;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.post.domain.Post;
import com.vibenote.post.dto.PostAnalysisAttachment;
import org.junit.jupiter.api.Test;

/** WP-1 AC22 (V4): 볼 수 없는 첨부 분석은 id도 주지 않는다. 주인은 지금처럼 id·제목을 받는다. */
class PostAnalysisAttachmentTest {

    private static Post row(boolean isPublic, boolean deleted) {
        Post post = new Post();
        post.setAnalysisId(15L);
        post.setAnalysisOwnerId(7L);
        post.setAnalysisPublic(isPublic);
        post.setAnalysisOwnerActive(true);
        post.setAnalysisDeleted(deleted);
        post.setAnalysisTitle("쇼핑몰 과제");
        post.setAnalysisProjectName("shop-backend");
        return post;
    }

    @Test
    void AC22_비공개로_바뀐_첨부는_남과_비회원에게_id_없이_viewable_false() {
        for (Long viewer : new Long[] {8L, null}) {
            assertThat(PostAnalysisAttachment.from(row(false, false), viewer))
                    .isEqualTo(new PostAnalysisAttachment(null, false, null, null));
        }
    }

    @Test
    void AC22_삭제된_첨부는_누구에게도_id가_없다() {
        for (Long viewer : new Long[] {7L, 8L, null}) {
            assertThat(PostAnalysisAttachment.from(row(true, true), viewer))
                    .isEqualTo(new PostAnalysisAttachment(null, false, null, null));
        }
    }

    @Test
    void AC22_주인은_비공개여도_id와_제목을_받는다() {
        assertThat(PostAnalysisAttachment.from(row(false, false), 7L))
                .isEqualTo(new PostAnalysisAttachment(15L, true, "쇼핑몰 과제", "shop-backend"));
    }
}
