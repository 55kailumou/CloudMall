<template>
  <div class="app-root">
    <div class="glass-ambient-canvas" aria-hidden="true">
      <div class="glass-aurora-layer">
        <span class="glass-aurora-stream glass-aurora-stream--cyan" />
        <span class="glass-aurora-stream glass-aurora-stream--indigo" />
        <span class="glass-aurora-stream glass-aurora-stream--rose" />
        <span class="glass-aurora-stream glass-aurora-stream--mint" />
        <span class="glass-aurora-ribbon glass-aurora-ribbon--primary" />
        <span class="glass-aurora-ribbon glass-aurora-ribbon--secondary" />
      </div>
      <span class="glass-ambient-grid" />
    </div>
    <router-view />
  </div>
</template>

<script setup>
</script>

<style scoped>
.app-root {
  position: relative;
  min-height: 100dvh;
}
</style>
