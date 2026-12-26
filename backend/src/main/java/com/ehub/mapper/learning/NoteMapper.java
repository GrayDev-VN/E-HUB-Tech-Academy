package com.ehub.mapper.learning;

import com.ehub.dto.learning.NoteResponse;
import com.ehub.entity.learning.Note;
import org.springframework.stereotype.Component;

@Component
public class NoteMapper {
    public NoteResponse toResponse(Note note) {
        return new NoteResponse(note.getId(), note.getCourseVideoId(), note.getTimestampSeconds(),
                note.getContent(), note.getCreatedAt(), note.getUpdatedAt());
    }
}
