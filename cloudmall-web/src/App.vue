<template>
  <div class="app-root">
    <div class="glass-ambient-canvas" aria-hidden="true">
      <span class="glass-ambient-orb glass-ambient-orb--ice" />
      <span class="glass-ambient-orb glass-ambient-orb--mint" />
      <span class="glass-ambient-orb glass-ambient-orb--indigo" />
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
