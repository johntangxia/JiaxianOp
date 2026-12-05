import { createApp } from "vue";
import App from "./App.vue";
import router from "./router";
import { initLiquidGlass } from "./composables/useLiquidGlass";
import "./styles/motion.css";
import "./styles/theme.css";

initLiquidGlass();

createApp(App).use(router).mount("#app");
