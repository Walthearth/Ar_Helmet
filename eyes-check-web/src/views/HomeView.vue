<template>
  <div class="landing">
    <div class="notice">
      <AimOutlined /> AR 现场巡检遇到问题？
      <RouterLink to="/admin/devices">连接远程协助</RouterLink>
    </div>
    <section class="hero">
      <div class="copy">
        <span>AR 列控智能巡检平台</span>
        <h1>现场看得清<br />远程协作更高效</h1>
        <RouterLink to="/admin/record">进入巡检工作台 <ArrowRightOutlined /></RouterLink>
      </div>
      <div class="visual" aria-hidden="true">
        <div class="console">
          <header><ScanOutlined /> AR 现场视野　 /　 列控设备机柜 <small>模拟画面</small></header>
          <div class="workspace">
            <div class="camera">
              <div class="rack">
                <div v-for="n in 6" :key="n" class="unit">
                  <b>{{ ['TCC', 'CPU', 'PIO', 'NET', 'CAN', 'PWR'][n - 1] }}</b
                  ><i v-for="j in 9" :key="j"></i>
                </div>
              </div>
              <div class="target"></div>
              <em>列控主机 · 指示灯</em>
            </div>
            <aside>
              日常巡检 <small>02 / 04</small>
              <hr />
              <p>✓　机柜外观检查</p>
              <p class="active">◎　主机指示灯检查</p>
              <p>○　网络连接检查</p>
              <p>○　电源状态检查</p>
              <hr />
              <strong>✧　AI 列控助手</strong>
              <p>对照作业指导书，逐项核对设备指示灯状态。</p>
            </aside>
          </div>
          <footer>◉　现场画面　　　 ⌖　画面标注　　　 ◇　远程协助</footer>
        </div>
      </div>
    </section>
    <section class="tools">
      <h2>巡检工具</h2>
      <div class="cards">
        <RouterLink v-for="tool in tools" :key="tool.url" :to="tool.url"
          ><component :is="tool.icon" />
          <h3>{{ tool.name }} <ArrowRightOutlined /></h3>
          {{ tool.desc }}</RouterLink
        >
      </div>
    </section>
    <div class="end">湖北汉十城际铁路有限责任公司　 /　 AR 列控智能巡检平台</div>
  </div>
</template>
<script setup lang="ts">
import {
  ArrowRightOutlined,
  ScanOutlined,
  AimOutlined,
  ReadOutlined,
  RobotOutlined,
  VideoCameraOutlined,
} from '@ant-design/icons-vue'
const tools = [
  {
    name: '作业指导书',
    desc: '查看作业指导书，核对设备检查步骤。',
    url: '/admin/guide',
    icon: ReadOutlined,
  },
  {
    name: 'AI 列控助手',
    desc: '询问设备术语、巡检要点和常见问题。',
    url: '/common/AIChart',
    icon: RobotOutlined,
  },
  {
    name: '远程协助',
    desc: '选择现场设备，发起视频通话与画面标注。',
    url: '/admin/devices',
    icon: VideoCameraOutlined,
  },
]
</script>
<style scoped>
.landing {
  background: #101010;
  color: #eee;
  overflow: hidden;
}
.notice {
  background: #191919;
  text-align: center;
  line-height: 48px;
  color: #ddd;
  font-size: 14px;
}
.notice a {
  color: inherit;
  text-decoration: underline;
  text-underline-offset: 4px;
  margin-left: 8px;
}
.notice .anticon {
  color: #81abff;
  margin-right: 5px;
}
.hero,
.tools,
.end {
  width: 87.5%;
  max-width: 1500px;
  margin: auto;
}
.hero {
  height: clamp(600px, 53vw, 820px);
  display: flex;
  align-items: center;
  position: relative;
}
.copy {
  position: relative;
  z-index: 1;
}
.copy > span {
  display: inline-block;
  background: #202020;
  padding: 9px 12px;
  border-radius: 9px;
  font-size: 16px;
  color: #ddd;
}
h1 {
  font-size: clamp(40px, 3.8vw, 68px);
  line-height: 1.48;
  letter-spacing: -0.04em;
  margin: 20px 0 28px;
  font-weight: 700;
  background: linear-gradient(105deg, #919191, #fff 46%, #999);
  background-clip: text;
  color: transparent;
}
.copy a {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  background: white;
  color: black;
  font-size: 16px;
  padding: 10px 16px;
  border-radius: 11px;
}
.copy a:hover {
  background: #ddd;
}
.visual {
  position: absolute;
  right: -7%;
  width: 74%;
  height: 100%;
  display: grid;
  align-items: center;
  mask-image: radial-gradient(ellipse 53% 48% at 46% 49%, black 28%, transparent 100%);
  pointer-events: none;
}
.console {
  font-size: 1em;
  width: 96%;
  border: 1px solid #454545;
  background: #111;
  padding: 2em;
  border-radius: 1.6em;
  transform: perspective(1200px) rotateX(23deg) rotateZ(-13deg) skewX(6deg);
  opacity: 0.79;
  box-shadow: 0 0 60px #ffffff0d;
}
.visual {
  font-size: clamp(11px, 1.08vw, 18px);
}
header,
footer {
  padding: 1em;
  color: #bbb;
}
small {
  float: right;
  color: #aaa;
}
.workspace {
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  gap: 1em;
}
.camera,
aside {
  position: relative;
  border: 1px solid #464646;
  border-radius: 1em;
  padding: 1.5em;
  background: #171717;
}
.camera {
  background: repeating-linear-gradient(90deg, #181818, #242424 3%, #111 4%);
  overflow: hidden;
}
.rack {
  background: #151619;
  padding: 1em 1.4em;
  border: 1px solid #666;
  box-shadow: 0 0 0 7px #28292b;
}
.unit {
  height: 3.2em;
  background: linear-gradient(#393c41, #222427);
  border: 2px solid #111;
  display: flex;
  align-items: center;
  justify-content: space-around;
}
.unit b {
  font: 0.82em monospace;
  color: #ccc;
}
.unit i {
  height: 68%;
  width: 6%;
  background: repeating-linear-gradient(#131416 0 2px, #47494e 2px 4px);
  border-top: 3px solid #70deb0;
}
.unit i:nth-child(4n) {
  border-color: #ffbb62;
}
.target {
  position: absolute;
  inset: 24% 7% 49%;
  border: 1px solid #76aaff;
  background: #388aff17;
  box-shadow: 0 0 18px #448aff26;
}
.target:before,
.target:after {
  content: '';
  position: absolute;
  inset: -2px;
  border: 3px solid #91bfff;
  clip-path: polygon(0 0, 8% 0, 8% 100%, 0 100%, 0 0, 92% 0, 100% 0, 100% 100%, 92% 100%, 92% 0);
}
em {
  position: absolute;
  top: 51%;
  left: 7%;
  background: #244d85;
  padding: 0.3em 0.7em;
  font-style: normal;
}
aside p {
  padding: 0.65em;
  margin: 0.2em 0;
  color: #aaa;
  line-height: 1.7;
}
.active {
  background: #21334d;
  color: #98c5ff;
  border-radius: 0.5em;
}
hr {
  border: 0;
  border-top: 1px solid #333;
  margin: 1em 0;
}
strong {
  color: #a3beff;
}
footer {
  text-align: center;
}
.tools {
  padding: 60px 0 100px;
  border-top: 1px solid #292929;
}
h2 {
  font-size: 36px;
  margin-bottom: 32px;
}
.cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.cards a {
  padding: 32px;
  color: #aaa;
  background: #171717;
  border: 1px solid #303030;
  border-radius: 18px;
  transition: 0.25s;
}
.cards a:hover {
  border-color: #777;
  transform: translateY(-4px);
}
.cards a > .anticon {
  font-size: 28px;
  color: #eee;
}
h3 {
  color: white;
  font-size: 22px;
  margin: 34px 0 10px;
}
h3 span {
  float: right;
}
.end {
  color: #888;
  padding: 30px 0;
  border-top: 1px solid #292929;
}
@media (max-width: 850px) {
  .hero {
    display: block;
    height: auto;
    padding-top: 70px;
  }
  .visual {
    position: relative;
    width: 118%;
    right: 9%;
    font-size: 1.55vw;
    height: 74vw;
  }
  .cards {
    grid-template-columns: 1fr;
  }
  .notice {
    font-size: 12px;
  }
  .tools {
    padding: 36px 0;
  }
  .copy > span {
    font-size: 14px;
  }
  h1 {
    font-size: clamp(32px, 8vw, 46px);
  }
}
</style>
