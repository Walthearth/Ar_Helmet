<template>
  <div class="home-container">
    <!-- 科技感背景网格 -->
    <div class="tech-grid"></div>

    <!-- 主横幅 -->
    <section class="hero">
      <div class="hero-bg">
        <img src="/images/bg.jpg" alt="背景" class="hero-bg-image" />
        <div class="hero-overlay"></div>
      </div>
      <div class="hero-content">
        <div class="hero-badge fade-in">
          <span class="badge-text">AR智能巡检系统</span>
        </div>
        <h1 class="hero-title fade-in">重新定义工业巡检的AR解决方案</h1>
        <p class="hero-subtitle fade-in">利用先进的虚拟现实技术，实现远程、安全、高效的设备巡检与维护，大幅降低运营成本，提高工作效率</p>
        <div class="hero-actions fade-in">
          <a-button type="primary" size="large" class="hero-btn">立即体验</a-button>
          <a-button type="default" size="large" ghost class="hero-btn">了解更多</a-button>
        </div>
      </div>
      <!-- 装饰性元素 -->
      <div class="hero-decoration">
        <div class="floating-circle circle-1"></div>
        <div class="floating-circle circle-2"></div>
        <div class="floating-circle circle-3"></div>
      </div>
    </section>

    <!-- 特性部分 -->
    <section class="features-section">
      <div class="section-header fade-in">
        <h2 class="section-title">核心特性</h2>
        <p class="section-subtitle">领先的AR技术，为工业巡检带来革命性变革</p>
      </div>
      <div class="features">
        <div class="feature-card fade-in">
          <div class="feature-icon-wrapper">
            <div class="feature-icon-bg"><IconFont type="icon-2zidonghuifu" class="lagerIcon"/></div>
            <i class="fas fa-glasses feature-icon"></i>
          </div>
          <h3 class="feature-title">沉浸式体验</h3>
          <p class="feature-desc">通过AR设备提供身临其境的巡检体验，实时查看设备状态和环境数据</p>
          <div class="feature-decoration"></div>
        </div>
        <div class="feature-card fade-in clickable-card" @click="goToDevices">
          <div class="feature-icon-wrapper">
            <div class="feature-icon-bg"><IconFont type="icon-yuanchengzhuomian" class="lagerIcon"/></div>
            <i class="fas fa-broadcast-tower feature-icon"></i>
          </div>
          <h3 class="feature-title">远程协作</h3>
          <p class="feature-desc">支持多用户同时在线，专家可远程指导现场人员进行设备维护</p>
          <div class="feature-decoration"></div>
        </div>
        <div class="feature-card fade-in clickable-card" @click="goToAIChart">
          <div class="feature-icon-wrapper">
            <div class="feature-icon-bg"><IconFont type="icon-VRtiyan-01" class="lagerIcon"/></div>
            <i class="fas fa-robot feature-icon"></i>
          </div>
          <h3 class="feature-title">AI辅助诊断</h3>
          <p class="feature-desc">集成人工智能算法，实现智能问答为巡检疑问提供解决方案</p>
          <div class="feature-decoration"></div>
        </div>
      </div>
    </section>



    <!-- CTA部分 -->
    <section class="cta-section fade-in">
      <div class="cta-bg">
        <img src="/images/head_bg.png" alt="CTA背景" class="cta-bg-image" />
        <div class="cta-overlay"></div>
      </div>
      <div class="cta-content">
        <h2 class="cta-title">开启智能巡检新时代</h2>
        <p class="cta-text">我们的AR巡检解决方案，提升效率、降低成本、保障安全</p>
        <a-button type="primary" size="large" class="cta-button">预约演示</a-button>
      </div>
    </section>

  </div>
</template>
<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const goToDevices = () => {
  router.push('/admin/devices')
}

const goToAIChart = () => {
  router.push('/common/AIChart')
}

onMounted(() => {
  // 添加滚动动画效果
  const fadeElements = document.querySelectorAll('.fade-in');

  const fadeObserver = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
      }
    });
  }, { threshold: 0.1 });

  fadeElements.forEach(element => {
    fadeObserver.observe(element);
  });
});
</script>

<style scoped>
.home-container {
  position: relative;
  min-height: 100vh;
  overflow-x: hidden;
  background: #ffffff;
}
.lagerIcon{
  font-size:60px;
}

/* 科技感背景网格 */
.tech-grid {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image:
    linear-gradient(rgba(24, 144, 255, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(24, 144, 255, 0.05) 1px, transparent 1px);
  background-size: 50px 50px;
  pointer-events: none;
  z-index: 0;
  opacity: 0.5;
}

/* 主横幅样式 */
.hero {
  position: relative;
  min-height: 93vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 120px 20px 80px;
  overflow: hidden;
  background: linear-gradient(180deg, #f8f9ff 0%, #ffffff 100%);
}

.hero-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.hero-bg-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.15;
}

.hero-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  /*background: linear-gradient(180deg, rgba(255, 255, 255, 0.9) 0%, rgba(248, 249, 255, 0.8) 100%);*/
  background-color: #050d19;
  background-image: radial-gradient(circle at 50% 50%, #0b1a3a 0%, #050d19 100%);
}

.hero-content {
  position: relative;
  z-index: 2;
  max-width: 1200px;
  width: 100%;
}

.hero-badge {
  display: inline-block;
  padding: 8px 20px;
  background: linear-gradient(135deg, rgba(24, 144, 255, 0.1) 0%, rgba(114, 46, 209, 0.1) 100%);
  border: 1px solid rgba(24, 144, 255, 0.3);
  border-radius: 30px;
  margin-bottom: 30px;
  backdrop-filter: blur(10px);
}

.badge-text {
  color: #1890ff;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 1px;
}

.hero-title {
  font-size: 56px;
  font-weight: 800;
  background: linear-gradient(135deg, #00f2ff 0%, #00f2ff 50%, #00f2ff 100%);
  text-shadow: 0 0 10px rgba(0, 242, 255, 0.6);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin-bottom: 30px;
  line-height: 1.2;
  letter-spacing: -1px;
}

.hero-subtitle {
  font-size: 22px;
  max-width: 800px;
  margin: 0 auto 40px;
  line-height: 1.8;
  color: #d3d3d3;
}

.hero-actions {
  display: flex;
  gap: 20px;
  justify-content: center;
  flex-wrap: wrap;
}

.hero-btn {
  min-width: 160px;
  height: 50px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;
  transition: all 0.3s;
}

.hero-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(24, 144, 255, 0.2);
}

/* 装饰性浮动圆圈 */
.hero-decoration {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
  pointer-events: none;
}

.floating-circle {
  position: absolute;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(24, 144, 255, 0.08) 0%, transparent 70%);
  animation: float 20s infinite ease-in-out;
}

.circle-1 {
  width: 300px;
  height: 300px;
  top: 10%;
  left: 10%;
  animation-delay: 0s;
}

.circle-2 {
  width: 200px;
  height: 200px;
  top: 60%;
  right: 15%;
  animation-delay: 5s;
  background: radial-gradient(circle, rgba(114, 46, 209, 0.08) 0%, transparent 70%);
}

.circle-3 {
  width: 150px;
  height: 150px;
  bottom: 20%;
  left: 20%;
  animation-delay: 10s;
  background: radial-gradient(circle, rgba(179, 127, 235, 0.08) 0%, transparent 70%);
}

@keyframes float {
  0%, 100% {
    transform: translate(0, 0) scale(1);
    opacity: 0.5;
  }
  33% {
    transform: translate(30px, -30px) scale(1.1);
    opacity: 0.7;
  }
  66% {
    transform: translate(-20px, 20px) scale(0.9);
    opacity: 0.6;
  }
}

/* 特性部分样式 */
.features-section,
.applications-section {
  position: relative;
  z-index: 2;
  padding: 100px 20px;
  max-width: 1400px;
  margin: 0 auto;
}

.section-header {
  text-align: center;
  margin-bottom: 60px;
}

.section-title {
  font-size: 42px;
  font-weight: 700;
  margin-bottom: 15px;
  position: relative;
  display: inline-block;
  background: linear-gradient(135deg, #1890ff 0%, #722ed1 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.section-title::after {
  content: '';
  position: absolute;
  bottom: -10px;
  left: 50%;
  transform: translateX(-50%);
  width: 100px;
  height: 4px;
  background: linear-gradient(90deg, #1890ff 0%, #722ed1 100%);
  border-radius: 2px;
}

.section-subtitle {
  font-size: 18px;
  color: #666;
  margin-top: 20px;
}

.features {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 40px;
  margin-top: 60px;
}

.feature-card {
  position: relative;
  background: #ffffff;
  border-radius: 20px;
  padding: 40px 30px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  border: 2px solid rgba(24, 144, 255, 0.1);
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
}

.feature-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, rgba(24, 144, 255, 0.03) 0%, rgba(114, 46, 209, 0.03) 100%);
  opacity: 0;
  transition: opacity 0.4s;
}

.feature-card:hover {
  transform: translateY(-15px) scale(1.02);
  box-shadow: 0 20px 40px rgba(24, 144, 255, 0.15), 0 0 60px rgba(114, 46, 209, 0.1);
  border-color: rgba(24, 144, 255, 0.4);
}

.clickable-card {
  cursor: pointer;
}

.feature-card:hover::before {
  opacity: 1;
}

.feature-icon-wrapper {
  position: relative;
  width: 100px;
  height: 100px;
  margin-bottom: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.feature-icon-bg {
  position: absolute;
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, rgba(24, 144, 255, 0.1) 0%, rgba(114, 46, 209, 0.1) 100%);
  border-radius: 50%;
  animation: pulse-glow 3s ease-in-out infinite;
}

@keyframes pulse-glow {
  0%, 100% {
    box-shadow: 0 0 20px rgba(24, 144, 255, 0.15);
  }
  50% {
    box-shadow: 0 0 40px rgba(24, 144, 255, 0.25), 0 0 60px rgba(114, 46, 209, 0.15);
  }
}

.feature-icon {
  position: relative;
  z-index: 1;
  font-size: 48px;
  color: #1890ff;
}

.feature-title {
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 20px;
  color: #333;
}

.feature-desc {
  font-size: 16px;
  line-height: 1.8;
  color: #666;
}

.feature-decoration {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: linear-gradient(90deg, transparent 0%, #1890ff 50%, transparent 100%);
  opacity: 0;
  transition: opacity 0.4s;
}

.feature-card:hover .feature-decoration {
  opacity: 1;
}


.app-icon i {
  font-size: 36px;
  color: #1890ff;
}




/* 底部CTA */
.cta-section {
  position: relative;
  z-index: 2;
  margin: 100px 20px;
  border-radius: 24px;
  overflow: hidden;
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1890ff 0%, #722ed1 100%);
  box-shadow: 0 10px 40px rgba(24, 144, 255, 0.2);
}

.cta-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.cta-bg-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.15;
}

.cta-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, rgba(24, 144, 255, 0.95) 0%, rgba(114, 46, 209, 0.95) 100%);
}

.cta-content {
  position: relative;
  z-index: 2;
  text-align: center;
  padding: 60px 40px;
  max-width: 800px;
}

.cta-title {
  font-size: 42px;
  font-weight: 700;
  margin-bottom: 20px;
  color: #fff;
}

.cta-text {
  font-size: 18px;
  margin-bottom: 40px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.95);
}

.cta-button {
  min-width: 180px;
  height: 50px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.2);
  border: 2px solid rgba(255, 255, 255, 0.5);
  color: #fff;
  transition: all 0.3s;
  backdrop-filter: blur(10px);
}

.cta-button:hover {
  background: rgba(255, 255, 255, 0.3);
  border-color: rgba(255, 255, 255, 0.8);
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.2);
}

/* 动画效果 */
.fade-in {
  opacity: 0;
  transform: translateY(30px);
  transition: opacity 0.8s ease-out, transform 0.8s ease-out;
}

.fade-in.visible {
  opacity: 1;
  transform: translateY(0);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .hero {
    min-height: 80vh;
    padding: 80px 20px 60px;
  }

  .hero-title {
    font-size: 36px;
  }

  .hero-subtitle {
    font-size: 18px;
  }

  .section-title {
    font-size: 32px;
  }

  .features,
  .applications {
    grid-template-columns: 1fr;
    gap: 30px;
  }

  .features-section,
  .applications-section {
    padding: 60px 20px;
  }

  .stats-container {
    grid-template-columns: repeat(2, 1fr);
    gap: 30px;
    padding: 40px 20px;
  }

  .stat-number {
    font-size: 36px;
  }

  .cta-title {
    font-size: 32px;
  }

  .hero-actions {
    flex-direction: column;
    align-items: center;
  }

  .hero-btn {
    width: 100%;
    max-width: 280px;
  }
}

@media (max-width: 480px) {
  .stats-container {
    grid-template-columns: 1fr;
  }
}
</style>
