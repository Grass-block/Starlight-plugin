package org.atcgroup.starlight.bundle.customization;

import me.gb2022.gluon.service.ApplicationService;
import me.gb2022.gluon.service.ServiceHolder;
import me.gb2022.gluon.service.ServiceInject;
import org.atcraftmc.starlight.framework.service.BukkitService;
import org.bukkit.event.EventHandler;

@ApplicationService(id = "custom-item-model", impl = CustomItemModelService.class, export = true)
public final class CustomItemModelService implements BukkitService {
    @ServiceInject
    public static final ServiceHolder<CustomItemModelService> INSTANCE = new ServiceHolder<>();

    public static CustomItemModelService instance() {
        return INSTANCE.get();
    }



    @EventHandler
    public void onCustomItemRegister(){

    }


}
