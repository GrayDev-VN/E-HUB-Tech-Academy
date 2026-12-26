import "./CourseCover.css";
import { useState } from "react";

const palettes = ["peach", "sand", "blue", "mint", "lavender", "sage"];

export default function CourseCover({ course }) {
  const [failedUrl, setFailedUrl] = useState("");
  const url = course.coverUrl;
  const key = String(course.slug || course.id || course.title);
  const index = [...key].reduce((sum, character) => sum + character.codePointAt(0), 0);
  return (
    <div className="course-type-cover" data-palette={palettes[index % palettes.length]} aria-hidden="true">
      {url && failedUrl !== url ? <img src={url} alt="" loading="lazy" onError={() => setFailedUrl(url)} /> :
        <span>{course.title}</span>}
    </div>
  );
}
