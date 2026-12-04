# Vue 与 React 使用手册（扩展 · 卷二：React 基础）

> 这一卷讲 React：JSX、组件、状态、副作用，以及和 Vue 的对照。
> 学完两边都能看懂，选哪个看团队和场景。

---

## 目录

1. [React 是什么](#1-react-是什么)
2. [快速上手](#2-快速上手)
3. [JSX](#3-jsx)
4. [组件与 props](#4-组件与-props)
5. [状态 useState](#5-状态-usestate)
6. [事件与表单](#6-事件与表单)
7. [列表与条件渲染](#7-列表与条件渲染)
8. [副作用 useEffect](#8-副作用-useeffect)
9. [与 Vue 的对照](#9-与-vue-的对照)
10. [本卷小结与练习](#10-本卷小结与练习)

---

## 1. React 是什么

React 是「用 JavaScript 写界面」的库。

| 特点 | 说明 |
| --- | --- |
| 声明式 | 描述界面，状态变了自己重渲染 |
| 组件化 | 一切皆组件 |
| 单向数据流 | props 从父到子 |
| 虚拟 DOM | 只更新变化的部分 |

核心思想：**UI = f(state)**，状态决定界面，不用手动改 DOM。

---

## 2. 快速上手

```bash
npm create vite@latest my-app -- --template react
cd my-app
npm install
npm run dev
```

目录：

```
my-app/
├── index.html
├── package.json
└── src/
    ├── main.jsx         入口
    ├── App.jsx          根组件
    └── components/
```

`main.jsx`：

```jsx
import React from "react";
import ReactDOM from "react-dom/client";
import App from "./App.jsx";

ReactDOM.createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
```

---

## 3. JSX

JSX 是「在 JS 里写 HTML 的语法糖」：

```jsx
const name = "小明";
const el = <h1>你好，{name}</h1>;
```

规则：

| 规则 | 说明 |
| --- | --- |
| 表达式用 `{}` | `{count + 1}` |
| `class` 写成 `className` | `className="box"` |
| `for` 写成 `htmlFor` | `<label htmlFor="a">` |
| 自闭合 | `<img />`、`<input />` |
| 只能一个根元素 | 多个用 `<>...</>` 包裹 |
| 样式是对象 | `style={{ color: "red" }}` |

```jsx
function Profile() {
  return (
    <>
      <h1 className="title">个人资料</h1>
      <img src="/avatar.png" alt="头像" />
      <p style={{ color: "#666" }}>年龄：{18 + 1}</p>
    </>
  );
}
```

---

## 4. 组件与 props

```jsx
// 组件：首字母大写
function Hello({ name = "同学" }) {
  return <p>你好，{name}</p>;
}

// 使用
function App() {
  return (
    <div>
      <Hello name="小明" />
      <Hello />
    </div>
  );
}
```

props 规则：

| 点 | 说明 |
| --- | --- |
| 只读 | 子组件不能改 props |
| 传函数 | 用来和父组件通信 |
| 默认值 | 解构默认值 |
| children | 标签内的内容 |

```jsx
function Card({ title, children }) {
  return (
    <div className="card">
      <h3>{title}</h3>
      {children}
    </div>
  );
}

<Card title="设备">
  <p>温度：26.4</p>
</Card>
```

---

## 5. 状态 useState

```jsx
import { useState } from "react";

function Counter() {
  const [count, setCount] = useState(0);

  return (
    <div>
      <p>计数：{count}</p>
      <button onClick={() => setCount(count + 1)}>加一</button>
    </div>
  );
}
```

要点：

| 点 | 说明 |
| --- | --- |
| `useState(初始值)` | 返回 `[值, setter]` |
| 不能直接改 | `count++` 无效 |
| 依赖旧值 | 用 `setCount(c => c + 1)` |
| 对象要展开 | `setUser({ ...user, name: "x" })` |

---

## 6. 事件与表单

```jsx
function Form() {
  const [name, setName] = useState("");

  function handleSubmit(e) {
    e.preventDefault();          // 阻止刷新
    console.log("提交：", name);
  }

  return (
    <form onSubmit={handleSubmit}>
      <input
        value={name}
        onChange={(e) => setName(e.target.value)}
        placeholder="请输入"
      />
      <button type="submit">提交</button>
    </form>
  );
}
```

受控组件：值由 state 控制。

```jsx
<select value={city} onChange={e => setCity(e.target.value)}>
  <option value="bj">北京</option>
  <option value="sh">上海</option>
</select>
```

---

## 7. 列表与条件渲染

### 7.1 条件

```jsx
{isLogin ? <p>欢迎回来</p> : <p>请登录</p>}
{hasError && <p className="error">出错了</p>}
```

### 7.2 列表

```jsx
function List({ items }) {
  return (
    <ul>
      {items.map((item) => (
        <li key={item.id}>{item.name}</li>
      ))}
    </ul>
  );
}
```

`key` 必须唯一且稳定，别用数组下标（删除会错乱）。

---

## 8. 副作用 useEffect

```jsx
import { useEffect, useState } from "react";

function UserList() {
  const [users, setUsers] = useState([]);

  useEffect(() => {
    fetch("/api/users")
      .then(res => res.json())
      .then(setUsers);
  }, []);          // 空数组：只在挂载时执行一次

  return <ul>{users.map(u => <li key={u.id}>{u.name}</li>)}</ul>;
}
```

依赖数组：

| 写法 | 执行时机 |
| --- | --- |
| `[]` | 挂载一次 |
| `[a]` | 挂载 + a 变化 |
| 不写 | 每次渲染都执行（慎用） |

清理副作用：

```jsx
useEffect(() => {
  const timer = setInterval(() => console.log("tick"), 1000);
  return () => clearInterval(timer);   // 卸载时清理
}, []);
```

---

## 9. 与 Vue 的对照

| 能力 | Vue | React |
| --- | --- | --- |
| 模板 | `.vue` 模板 + 指令 | JSX |
| 状态 | `ref` / `reactive` | `useState` |
| 计算 | `computed` | 直接算或用 `useMemo` |
| 监听 | `watch` | `useEffect` |
| 条件 | `v-if` | `{cond && ...}` 或三元 |
| 循环 | `v-for` | `map` |
| 事件 | `@click` | `onClick` |
| 双向绑定 | `v-model` | 受控组件 |
| 父→子 | `props` | `props` |
| 子→父 | `emit` | 回调函数 |
| 路由 | vue-router | react-router |
| 状态管理 | Pinia | Redux / Zustand |
| 入口 | `createApp` | `createRoot` |

选型：

| 情况 | 建议 |
| --- | --- |
| 团队没经验、要快 | Vue（上手更快） |
| 大厂/复杂应用 | React（生态大） |
| 不想学模板语法 | React |
| 喜欢模板分离 | Vue |

---

## 10. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| JSX | `{}` 写表达式，`className` 不是 class |
| 组件 | 首字母大写，props 只读 |
| 状态 | `useState`，用 setter 改 |
| 列表 | `map` + `key` |
| 副作用 | `useEffect`，依赖数组控制 |
| 通信 | 父传 props，子调回调 |

### 练习

1. 用 Vite 建 React 项目，做一个计数器；
2. 做一个待办清单：`useState` 存数组，增删改；
3. 用 `useEffect` 从接口拉数据渲染列表；
4. 写一个 `Card` 组件，接收 `title` 和 `children`。

---
