import { useSyncExternalStore } from "react";
import {
  emptySupportSnapshot,
  getSupportSnapshot,
  parseSupportRequests,
  subscribeToSupportRequests,
} from "@/services/supportService.js";

export default function useSupportRequests() {
  const snapshot = useSyncExternalStore(
    subscribeToSupportRequests,
    getSupportSnapshot,
    emptySupportSnapshot,
  );
  return parseSupportRequests(snapshot);
}
