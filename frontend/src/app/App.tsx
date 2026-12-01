import { RouterProvider } from "react-router-dom";
import { Providers } from "./providers";
import { AppTokenSync } from "./AppTokenSync";
import { router } from "./router";

function App() {
  return (
    <Providers>
      <AppTokenSync />
      <RouterProvider router={router} />
    </Providers>
  );
}

export default App;
