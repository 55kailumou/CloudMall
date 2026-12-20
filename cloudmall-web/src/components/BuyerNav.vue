<template></template>

<script setup>
function loadCartCount() {
  window.dispatchEvent(new CustomEvent('cloudmall:cart-updated'))
}

defineExpose({ loadCartCount })
</script>
