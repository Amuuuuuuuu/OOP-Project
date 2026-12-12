package model.interfaces;

import model.enums.*;
/**
 * Définit les opérations que les classes concernées doivent fournir.
 */
public interface Notifiable {
    boolean accepteCanal(CanalNotification canal);
}
