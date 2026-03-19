# DoodleGo 设计文档

## 1. 项目简介
DoodleGo 是一款 Android 绘图应用程序，旨在提供简洁流畅的绘图体验。用户可以使用画笔进行创作，使用橡皮擦进行修改，并根据需要选择不同的绘图难度（可能用于后续的游戏化功能）。

## 2. 架构设计
本项目采用 **MVVM (Model-View-ViewModel)** 架构模式，以实现 UI 逻辑与业务逻辑的分离，确保代码的可维护性和可测试性。

### 架构图示
```mermaid
graph TD
    User((User)) -->|Interacts| View[MainActivity / Views]
    View -->|Observes| ViewModel[DrawingViewModel]
    View -->|Calls| ViewModel
    ViewModel -->|Exposes State| State[DrawingUiState]
    ViewModel -->|Updates| State
```

## 3. 核心组件

### 3.1 View 层
View 层负责 UI 的展示和用户交互的捕捉。

*   **[MainActivity](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/MainActivity.kt)**
    *   **职责**: 应用入口，负责组装各个 UI 组件，观察 ViewModel 的状态流，并将状态变更分发给子 View。
    *   **特性**: 实现了沉浸式全屏模式，隐藏系统状态栏和导航栏。
    
*   **[DrawingSurfaceView](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingSurfaceView.kt)**
    *   **职责**: 核心绘图区域。
    *   **实现**: 继承自 `SurfaceView`，利用 `SurfaceHolder` 进行高性能绘图。
    *   **技术细节**:
        *   采用双缓冲机制 (`extraBitmap`, `extraCanvas`) 保存已完成的绘图内容。
        *   引入 **[StrokeElement](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/StrokeElement.kt)** 类解耦绘图数据与视图逻辑。
        *   **绘制策略**:
            1.  历史笔画缓存于 `extraBitmap` 中。
            2.  当前正在绘制的笔画 (`currentStroke`) 实时以矢量路径形式叠加绘制。
            3.  笔画结束 (`ACTION_UP`) 时，将当前路径“固化”绘制到 `extraBitmap` 中。
        *   处理 `onTouchEvent` 实现贝塞尔曲线平滑绘制。
        *   支持 `BRUSH` (画笔) 和 `ERASER` (橡皮擦) 两种模式。

*   **[StrokeElement](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/StrokeElement.kt)**
    *   **职责**: 数据模型，表示单次笔画操作。
    *   **属性**: 包含路径 (`Path`)、颜色 (`color`)、粗细 (`width`)、工具类型 (`toolType`)。

*   **[DrawingToolbar](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingToolbar.kt)**
    *   **职责**: 底部工具栏，提供工具切换、画笔颜色选择、橡皮擦大小选择及清空画布入口。
    *   **实现**: 自定义 `LinearLayout`。
    *   **交互**:
        *   通过 Lambda 回调 `onToolSelected` 切换画笔/橡皮擦。
        *   通过 Lambda 回调 `onBrushClick` 触发颜色选择（仅在当前已选中画笔时触发）。
        *   通过 Lambda 回调 `onEraserClick` 触发橡皮擦大小选择（仅在当前已选中橡皮擦时触发）。
        *   通过 Lambda 回调 `onClearClick` 触发清空画布操作。
    *   **状态更新**: 通过 `render(state)` 方法响应式地更新按钮的选中视觉状态。

*   **[ColorWheelView](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/ColorWheelView.kt)**
    *   **职责**: 提供圆形光谱色板，用于选择画笔颜色。
    *   **实现**: 自定义 `View`，使用 `SweepGradient` 绘制光谱圆环。
    *   **交互**: 支持点击或滑动选择颜色，通过 `onColorSelected` 回调选中的颜色值。

### 3.2 ViewModel 层
ViewModel 层负责管理 UI 状态和业务逻辑。

*   **[DrawingViewModel](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingViewModel.kt)**
    *   **职责**: 持有并管理 `DrawingUiState`。
    *   **实现**: 使用 `MutableStateFlow` 存储状态，对外暴露不可变的 `StateFlow`。
    *   **动作**:
        *   `selectTool`: 切换工具（画笔/橡皮擦）。
        *   `selectColor`: 选择颜色（会自动切换回画笔模式）。
        *   `selectEraserSize`: 选择橡皮擦大小 (小/中/大)。
        *   `selectDifficulty`: 选择难度 (简单/中等/困难)。
        *   `setPlayerCount`: 设置玩家人数 (1-3人)。

### 3.3 Model / State 层
*   **[DrawingUiState](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingViewModel.kt)**
    *   **定义**: 数据类 (Data Class)，描述单一事实来源 (Single Source of Truth) 的 UI 状态。
    *   **属性**:
        *   `selectedTool`: [ToolType](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingViewModel.kt) (枚举: BRUSH, ERASER)
        *   `selectedDifficulty`: [Difficulty](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingViewModel.kt) (枚举: SIMPLE, MEDIUM, HARD)
        *   `selectedColor`: Int (当前选中的画笔颜色)
        *   `selectedEraserSize`: [EraserSize](file:///Users/pep/Desktop/github/DoodleGo/DoodleGo/app/src/main/java/com/example/doodlego/DrawingViewModel.kt) (枚举: SMALL, MEDIUM, LARGE)
        *   `playerCount`: Int (玩家人数)

## 4. 关键流程

### 4.1 绘图流程
1.  用户在 `DrawingSurfaceView` 上触摸屏幕。
2.  `onTouchEvent` 捕获 ACTION_DOWN, ACTION_MOVE, ACTION_UP 事件。
3.  使用 `Path` 对象记录触摸轨迹。
4.  在 `extraCanvas` (Bitmap) 上绘制路径。
5.  通过 `SurfaceHolder.lockCanvas()` 获取屏幕 Canvas，将 Bitmap 绘制到屏幕上。

### 4.2 工具切换流程
1.  用户点击 `DrawingToolbar` 上的“橡皮擦”按钮。
2.  `DrawingToolbar` 触发 `onToolSelected(ToolType.ERASER)` 回调。
3.  `MainActivity` 接收回调并调用 `viewModel.selectTool(ToolType.ERASER)`。
4.  `DrawingViewModel` 更新 `_uiState`。
5.  `MainActivity` 观察到 `uiState` 变化。
6.  `MainActivity` 调用 `drawingSurface.setTool(ToolType.ERASER)` 更新画笔属性。
7.  `MainActivity` 调用 `drawingToolbar.render(state)` 更新按钮高亮状态。

### 4.3 颜色选择流程
1.  用户点击 `DrawingToolbar` 上的“画笔”按钮。
    *   若当前未选中画笔：切换到画笔模式。
    *   若当前已选中画笔：触发 `onBrushClick` 回调，显示色盘弹窗。
2.  `MainActivity` 显示 `ColorWheelView`。
3.  用户在色盘上点击或滑动选择颜色。
4.  `ColorWheelView` 触发 `onColorSelected` 回调。
5.  `MainActivity` 调用 `viewModel.selectColor(color)`。
6.  `DrawingViewModel` 更新 `_uiState` 中的 `selectedColor`。
7.  `MainActivity` 观察到状态变化，更新 `DrawingSurfaceView` 的画笔颜色。

### 4.4 橡皮擦大小选择流程
1.  用户点击 `DrawingToolbar` 上的“橡皮擦”按钮。
    *   若当前未选中橡皮擦：切换到橡皮擦模式。
    *   若当前已选中橡皮擦：触发 `onEraserClick` 回调，显示大小选择弹窗。
2.  `MainActivity` 显示 `AlertDialog` 供用户选择（小/中/大）。
3.  用户选择大小。
4.  `MainActivity` 调用 `viewModel.selectEraserSize(size)`。
5.  `DrawingViewModel` 更新 `_uiState` 中的 `selectedEraserSize`。
6.  `MainActivity` 观察到状态变化，更新 `DrawingSurfaceView` 的橡皮擦粗细。

### 4.5 游戏设置流程
1.  用户点击主界面左下角的“设置”按钮。
2.  `MainActivity` 调用 `showSettingsDialog()` 显示设置弹窗。
3.  弹窗展示当前“游戏难度”和“玩家人数”。
4.  用户点击对应条目进行循环切换：
    *   难度：简单 -> 中等 -> 困难 -> 简单
    *   人数：1人 -> 2人 -> 3人 -> 1人
5.  每次切换调用 ViewModel 对应方法 (`selectDifficulty` / `setPlayerCount`) 更新状态。
6.  弹窗刷新显示最新状态。

## 5. 技术栈
*   **编程语言**: Kotlin
*   **最低支持版本 (Min SDK)**: API 24 (Android 7.0)
*   **目标版本 (Target SDK)**: API 34 (Android 14)
*   **UI 组件**: Android View System (XML + Custom Views)
*   **异步处理**: Kotlin Coroutines & Flow
*   **依赖注入**: Hilt (目前使用默认的 ViewModelProvider，尚未引入 Hilt，但架构已为 DI 做好准备)
