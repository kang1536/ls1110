package jf.gameserver.skills.effects;

import jf.gameserver.ai.CtrlEvent;
import jf.gameserver.cache.Msg;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.ChangeWaitType;
import jf.gameserver.network.l2.s2c.Revive;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.stats.Env;

public final class EffectFakeDeath extends Effect
{
    public EffectFakeDeath(final Env env, final EffectTemplate template) {
        super(env, template);
    }
    
    public void onStart() {
        super.onStart();
        final Player player = (Player)this.getEffected();
        player.abortCast(true, false);
        player.abortAttack(true, false);
        player.setFakeDeath(true);
        player.getAI().notifyEvent(CtrlEvent.EVT_FAKE_DEATH, null, null);
        player.broadcastPacket(new ChangeWaitType(player, 2));
        player.broadcastCharInfo();
    }
    
    public void onExit() {
        super.onExit();
        final Player player = (Player)this.getEffected();
        player.setNonAggroTime(System.currentTimeMillis() + 5000L);
        player.setFakeDeath(false);
        player.broadcastPacket(new ChangeWaitType(player, 3));
        player.broadcastPacket(new Revive(player));
        player.broadcastCharInfo();
    }
    
    public boolean onActionTime() {
        if (this.getEffected().isDead()) {
            return false;
        }
        final double manaDam = this.calc();
        if (manaDam > this.getEffected().getCurrentMp() && this.getSkill().isToggle()) {
            this.getEffected().sendPacket(Msg.NOT_ENOUGH_MP);
            this.getEffected().sendPacket(new SystemMessage(749).addSkillName(this.getSkill().getId(), this.getSkill().getDisplayLevel()));
            return false;
        }
        this.getEffected().reduceCurrentMp(manaDam, null);
        return true;
    }
}
