plugins {
    `java-library`
}

description = "Platform abstraction SPI: window, graphics, input, audio and storage contracts."

// 纯契约模块，不依赖 AWT/Swing/JavaFX，也不依赖任何渲染后端。
