<script setup lang="ts">
import {ref,onMounted,onBeforeUnmount} from 'vue'
import {useRouter} from 'vue-router'
import {notices,safeNotificationTarget} from '@/api/notifications'
import type {Notice} from '@/api/notifications'
const count=ref(0),rows=ref<Notice[]>([]),error=ref(false),router=useRouter();let timer:ReturnType<typeof setInterval>|undefined,alive=true
async function refresh(){try{const r=await notices.count();if(alive)count.value=r.totalUnread}catch{if(alive)error.value=true}}
async function recent(){error.value=false;try{rows.value=(await notices.list({size:5})).records}catch{error.value=true}}
async function open(row:Notice){try{const current=await notices.read(row.id);await refresh();await router.push(safeNotificationTarget(current.actionTarget))}catch{error.value=true}}
onMounted(()=>{refresh();timer=setInterval(refresh,60000);window.addEventListener('notifications-changed',refresh)});onBeforeUnmount(()=>{alive=false;if(timer)clearInterval(timer);window.removeEventListener('notifications-changed',refresh)})
</script>
<template><el-popover placement="bottom-end" :width="320" trigger="click" @show="recent"><template #reference><button class="bell" :aria-label="`通知，${count} 条未读`"><svg aria-hidden="true" width="22" height="22" viewBox="0 0 24 24"><path d="M6 17h12l-2-4V9a4 4 0 0 0-8 0v4zm4 3h4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/></svg><span v-if="count" class="badge">{{count>99?'99+':count}}</span></button></template><div class="recent"><b>最近通知</b><p v-if="error">暂时无法读取通知</p><p v-else-if="!rows.length">暂时没有通知</p><button v-for="row in rows" :key="row.id" @click="open(row)"><strong>{{row.title}}</strong><small>{{row.childName||'我的账号'}} · {{new Date(row.createdAt).toLocaleDateString('zh-CN')}}</small></button><router-link to="/app/notifications">查看全部通知</router-link></div></el-popover></template>
<style scoped>.bell{position:relative;background:transparent;border:0;color:#245b67;cursor:pointer;padding:.5rem;display:inline-flex}.badge{position:absolute;top:-2px;right:-7px;background:#b63b3b;color:white;font-size:.75rem;border-radius:12px;padding:1px 5px}.recent{font-size:1rem}.recent button{display:block;text-align:left;width:100%;background:white;border:0;border-bottom:1px solid #dce2e8;padding:.85rem 0;cursor:pointer;color:#263b40}.recent small{display:block;font-size:.875rem;margin-top:.3rem}.recent a{display:block;margin-top:1rem}</style>
