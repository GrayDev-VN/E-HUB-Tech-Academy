import { useContext } from "react";
import DemoWorkspaceContext from "./DemoWorkspaceContext.js";
export default function useDemoWorkspace() {
  const workspace = useContext(DemoWorkspaceContext);
  if (!workspace) throw new Error("useDemoWorkspace must be used inside AppProviders.");
  return workspace;
}
