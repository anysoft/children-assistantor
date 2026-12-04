/* Push-only worker. No application shell or authenticated responses are cached. */
self.addEventListener('push',event=>{
 let payload={};try{payload=event.data?.json()||{}}catch{/* Invalid payload gets a safe generic notice. */}
 const id=String(payload.data?.notificationId||'');
 event.waitUntil(self.registration.showNotification(String(payload.title||'children-assistantor').slice(0,200),{
  body:String(payload.body||'你有一条新的通知，请登录查看。').slice(0,1000),icon:'/notification-icon.svg',badge:'/notification-icon.svg',
  tag:/^[1-9]\d*$/.test(id)?'notification-'+id:'children-assistantor',data:{notificationId:/^[1-9]\d*$/.test(id)?id:null,actionTarget:'/app/notifications'}
 }))
})
self.addEventListener('notificationclick',event=>{
 event.notification.close()
 // Payload URLs are never trusted. Inbox rechecks the current login and child permission.
 const target=new URL('/app/notifications',self.location.origin).href
 event.waitUntil(self.clients.matchAll({type:'window',includeUncontrolled:true}).then(async windows=>{
  for(const client of windows)if(new URL(client.url).origin===self.location.origin){await client.navigate(target);return client.focus()}
  return self.clients.openWindow(target)
 }))
})
