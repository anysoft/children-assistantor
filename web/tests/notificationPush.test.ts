import test from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {runInNewContext} from 'node:vm'

function worker(){
 const handlers:Record<string,(event:any)=>void>={},shown:any[]=[],opened:string[]=[]
 const self={
  location:{origin:'https://family.example'},
  addEventListener:(name:string,handler:(event:any)=>void)=>{handlers[name]=handler},
  registration:{showNotification:async(...args:any[])=>{shown.push(args)}},
  clients:{matchAll:async()=>[],openWindow:async(url:string)=>{opened.push(url)}}
 }
 runInNewContext(readFileSync(new URL('../public/notification-sw.js',import.meta.url),'utf8'),{self,URL})
 return {handlers,shown,opened}
}
test('push worker ignores injected targets and invalid identifiers',async()=>{
 const w=worker();let done:Promise<any>=Promise.resolve()
 w.handlers.push({data:{json:()=>({title:'提醒',body:'测试',data:{notificationId:'../../admin',actionTarget:'https://evil.example'}})},waitUntil:(p:Promise<any>)=>{done=p}})
 await done;assert.equal(w.shown[0][1].data.actionTarget,'/app/notifications');assert.equal(w.shown[0][1].data.notificationId,null)
})
test('push click opens only the same-origin inbox',async()=>{
 const w=worker();let done:Promise<any>=Promise.resolve(),closed=false
 w.handlers.notificationclick({notification:{data:{actionTarget:'https://evil.example'},close:()=>{closed=true}},waitUntil:(p:Promise<any>)=>{done=p}})
 await done;assert.equal(closed,true);assert.deepEqual(w.opened,['https://family.example/app/notifications'])
})
test('invalid push JSON degrades to a generic notification',async()=>{
 const w=worker();let done:Promise<any>=Promise.resolve()
 w.handlers.push({data:{json:()=>{throw new Error('invalid')}},waitUntil:(p:Promise<any>)=>{done=p}})
 await done;assert.equal(w.shown[0][0],'children-assistantor');assert.equal(w.shown[0][1].body,'你有一条新的通知，请登录查看。')
})
