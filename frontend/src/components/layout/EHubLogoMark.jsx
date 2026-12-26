import { GraduationCap } from "lucide-react";
import "./EHubLogoMark.css";

export default function EHubLogoMark({ className = "" }) {
  return (
    <span className={`ehub-logo-mark ${className}`} aria-hidden="true">
      <GraduationCap size={22} />
    </span>
  );
}
