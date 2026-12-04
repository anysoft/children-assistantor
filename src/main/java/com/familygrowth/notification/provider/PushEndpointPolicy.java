package com.familygrowth.notification.provider;
import com.familygrowth.notification.config.NotificationConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.net.*;
import java.util.Locale;
/** Exact configured hosts only; no redirects, wildcard suffixes, IP literals or local destinations. */
@Component @RequiredArgsConstructor public class PushEndpointPolicy {
 private final NotificationConfig config;
 public URI validate(String endpoint){try{var uri=URI.create(endpoint);String host=uri.getHost();if(endpoint.length()>2048||!"https".equals(uri.getScheme())||host==null||uri.getUserInfo()!=null||uri.getFragment()!=null||(uri.getPort()!=-1&&uri.getPort()!=443)||!config.getWebPush().getAllowedHosts().contains(host.toLowerCase(Locale.ROOT)))throw new IllegalArgumentException();for(var address:InetAddress.getAllByName(host))if(address.isAnyLocalAddress()||address.isLoopbackAddress()||address.isLinkLocalAddress()||address.isSiteLocalAddress()||address.isMulticastAddress()||(address.getAddress().length==16&&(address.getAddress()[0]&0xfe)==0xfc))throw new IllegalArgumentException();return uri;}catch(Exception e){throw new IllegalArgumentException("Push endpoint not permitted");}}
}
