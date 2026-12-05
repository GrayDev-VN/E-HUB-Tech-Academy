import { createContext } from "react";

// A dialog ref lets auth notifications stay inside the browser's top layer.
const DialogContext = createContext(null);
export default DialogContext;
