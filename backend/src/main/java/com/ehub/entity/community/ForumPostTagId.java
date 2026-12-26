package com.ehub.entity.community;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ForumPostTagId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "tag_id", nullable = false)
    private UUID tagId;
}