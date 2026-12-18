package com.niuqu.humanverification;
import com.terraformersmc.modmenu.api.*;
public final class MenuIntegration implements ModMenuApi {
    public ConfigScreenFactory<?> getModConfigScreenFactory(){return parent->new VerificationScreen(parent,-1,-1,null);}
}
