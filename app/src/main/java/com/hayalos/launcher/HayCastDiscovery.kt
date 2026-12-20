package com.hayalos.launcher

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.net.Inet4Address
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** DNS-SD discovery announces only an endpoint, never a pairing secret. */
internal object HayCastDiscovery {
    const val TYPE = "_haycast._tcp."
    data class Peer(val name:String,val host:String,val port:Int) {
        val pairingUrl get() = "http://$host:$port/pair"
    }
    private val mutablePeers=MutableStateFlow<List<Peer>>(emptyList())
    val peers=mutablePeers.asStateFlow()
    private val mutableStatus=MutableStateFlow("Keşif kapalı.")
    val status=mutableStatus.asStateFlow()
    private var manager:NsdManager?=null
    private var registration:NsdManager.RegistrationListener?=null
    private var discovery:NsdManager.DiscoveryListener?=null
    private var generation=0L
    private var ownName=""
    private var ownPort=0
    private val pending=ArrayDeque<NsdServiceInfo>()
    private val seen=mutableSetOf<String>()
    private var resolving=false

    @Synchronized fun advertise(context:Context,port:Int){
        stopAdvertising()
        val service=context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?:return
        manager=service
        ownPort=port
        val info=NsdServiceInfo().apply{
            serviceName="HayCast-"+android.os.Build.MODEL.filter{it.isLetterOrDigit() || it==' '}.take(32).ifBlank{"Android"}
            serviceType=TYPE
            setPort(port)
            setAttribute("version","1")
            setAttribute("transport","http")
        }
        val listener=object:NsdManager.RegistrationListener{
            override fun onServiceRegistered(info:NsdServiceInfo){synchronized(this@HayCastDiscovery){if(registration===this)ownName=info.serviceName}}
            override fun onRegistrationFailed(info:NsdServiceInfo,errorCode:Int){synchronized(this@HayCastDiscovery){if(registration===this){registration=null;ownPort=0;ownName=""}}}
            override fun onServiceUnregistered(info:NsdServiceInfo){}
            override fun onUnregistrationFailed(info:NsdServiceInfo,errorCode:Int){}
        }
        registration=listener
        runCatching{service.registerService(info,NsdManager.PROTOCOL_DNS_SD,listener)}.onFailure{registration=null;ownPort=0;ownName=""}
    }

    @Synchronized fun stopAdvertising(){
        registration?.let{listener->runCatching{manager?.unregisterService(listener)}}
        registration=null;ownName="";ownPort=0
    }

    @Synchronized fun scan(context:Context){
        stopScan()
        val service=context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?:run{mutableStatus.value="Ağ keşfi desteklenmiyor.";return}
        manager=service
        val epoch=++generation
        val listener=object:NsdManager.DiscoveryListener{
            override fun onDiscoveryStarted(type:String){synchronized(this@HayCastDiscovery){if(epoch==generation)mutableStatus.value="Yerel ağda cihazlar aranıyor…"}}
            override fun onServiceFound(info:NsdServiceInfo){synchronized(this@HayCastDiscovery){
                if(epoch!=generation || info.serviceName==ownName || !seen.add(info.serviceName) || pending.size>=32)return
                pending.addLast(info);resolveNext(service,epoch)
            }}
            override fun onServiceLost(info:NsdServiceInfo){synchronized(this@HayCastDiscovery){
                if(epoch!=generation)return
                seen.remove(info.serviceName);pending.removeAll{it.serviceName==info.serviceName}
                mutablePeers.value=mutablePeers.value.filterNot{it.name==info.serviceName}
            }}
            override fun onDiscoveryStopped(type:String){synchronized(this@HayCastDiscovery){if(epoch==generation)mutableStatus.value="Keşif durdu."}}
            override fun onStartDiscoveryFailed(type:String,errorCode:Int){synchronized(this@HayCastDiscovery){if(epoch==generation){stopScan();mutableStatus.value="Keşif başlatılamadı ($errorCode)."}}}
            override fun onStopDiscoveryFailed(type:String,errorCode:Int){}
        }
        discovery=listener
        mutableStatus.value="Yerel ağda cihazlar aranıyor…"
        runCatching{service.discoverServices(TYPE,NsdManager.PROTOCOL_DNS_SD,listener)}.onFailure{stopScan();mutableStatus.value="Ağ keşfi başlatılamadı."}
    }
    @Suppress("DEPRECATION")
    private fun resolveNext(service:NsdManager,epoch:Long){
        if(resolving || pending.isEmpty() || epoch!=generation)return
        val item=pending.removeFirst();resolving=true
        val listener=object:NsdManager.ResolveListener{
            override fun onResolveFailed(info:NsdServiceInfo,errorCode:Int){synchronized(this@HayCastDiscovery){if(epoch==generation){resolving=false;resolveNext(service,epoch)}}}
            override fun onServiceResolved(info:NsdServiceInfo){synchronized(this@HayCastDiscovery){
                if(epoch!=generation)return
                val address=info.host as? Inet4Address
                val host=address?.hostAddress.orEmpty()
                if(item.serviceName in seen && item.serviceName!=ownName && address?.isSiteLocalAddress==true && info.port in 1..65535){
                    val peer=Peer(item.serviceName.take(96),host,info.port)
                    mutablePeers.value=(mutablePeers.value.filterNot{it.name==peer.name}+peer).take(32)
                }
                resolving=false;resolveNext(service,epoch)
            }}
        }
        runCatching{service.resolveService(item,listener)}.onFailure{resolving=false;resolveNext(service,epoch)}
    }
    @Synchronized fun stopScan(){
        ++generation
        discovery?.let{listener->runCatching{manager?.stopServiceDiscovery(listener)}}
        discovery=null;pending.clear();seen.clear();resolving=false;mutablePeers.value=emptyList();mutableStatus.value="Keşif kapalı."
    }
}
