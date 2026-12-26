package com.ehub.entity.community;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "forum_post_tags")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class ForumPostTag {

    @EmbeddedId
    private ForumPostTagId id;
}