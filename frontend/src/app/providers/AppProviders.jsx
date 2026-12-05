import DemoWorkspaceContext from "./DemoWorkspaceContext.js";
import useDemoWorkspaceStore from "./useDemoWorkspaceStore.js";
export default function AppProviders({ children }) {
  const workspace = useDemoWorkspaceStore();
  return (
    <DemoWorkspaceContext.Provider value={workspace}>{children}</DemoWorkspaceContext.Provider>
  );
}
