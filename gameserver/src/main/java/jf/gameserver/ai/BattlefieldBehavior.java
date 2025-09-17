package jf.gameserver.ai;

import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.ScheduledFuture;
import java.util.Iterator;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.Creature;
import jf.gameserver.model.instances.TreasureChestInstance;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.World;
import jf.gameserver.scripts.VarPublic;
import jf.gameserver.templates.fakeplayer.FakePlayerAITemplate;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;


public class BattlefieldBehavior extends FakeAI
{
    private ScheduledFuture<?> _actionTask;
    private boolean _isRunOff;
    
    public BattlefieldBehavior(Player player, FakePlayerAITemplate aiTemplate) throws IOException 
	{
        super(player, aiTemplate);
    }
    
    public static void startTeleport_A(Player clanLeader) 
	{
        final Clan clan = clanLeader.getClan();
        if (clanLeader.isInStoreMode()) 
		{
            TradeHelper.addPartyStopPSS(clanLeader);
        }
        clanLeader.teleToLocation(70472, 127880, -3760);
        clanLeader.set_Bb(true);
        final List<Player> members = clan.getOnlineMembers(clanLeader.getObjectId());
        for (final Player member : members) 
		{
            if (member != null && member.getLevel() > 40) 
			{
                member.teleportTo(clanLeader, member, clanLeader.getLocRnd(), clanLeader.getReflectionId());
                member.set_Bb(true);
            }
        }
    }
    
    public static boolean isPlayerClanLeader(Player player)
	{
        return !player.isFakePlayer() && player.getClan() != null && player.getClan().getLeader().isClanLeader();
    }
    
    protected void followClanLeader(final Player player) 
	{
        final Player leader = getClanLeader(player);
        if (!player.isInRange(leader.getLoc(), 200L) && !player.isMoving) 
		{
            player.moveToLocation(leader.getLocRnd(), 100, true);
        }
    }
    
    protected Creature getNearestTarget(Player activeChar) 
	{
        Creature nearest_target = null;
        for (Creature cha : World.getAroundCharacters(activeChar, 5000, 200)) 
		{
            if (cha != null && !cha.isAlikeDead() && (!cha.isPlayer() || (cha.isPlayer() && cha.getClan() != activeChar.getClan() && cha.getPlayer().get_Bb()))) 
			{
                if (cha.isServitor()) 
				{
                    final Player owner = cha.getPlayer();
                    if (owner.getClan() == activeChar.getClan()) 
					{
                        continue;
                    }
                }
                if (cha.isBoss()) {
                    continue;
                }
                if (cha instanceof TreasureChestInstance) 
				{
                    continue;
                }
                if (nearest_target != null && activeChar.getDistance3D(cha) >= activeChar.getDistance3D(nearest_target)) 
				{
                    continue;
                }
                nearest_target = cha;
            }
        }
        if (nearest_target != null && activeChar.getTarget() != nearest_target) 
		{
            return nearest_target;
        }
        return null;
    }
    
    protected Creature getRndTarget(Player activeChar) 
	{
        final List<Creature> chas = World.getAroundCharacters(activeChar, 2000, 200);
        Collections.shuffle(chas);
        Creature priestTarget = null;
        for (final Creature cha : chas)
			{
            if (cha != null && !cha.isAlikeDead() && (!cha.isPlayer() || (cha.isPlayer() && cha.getClan() != activeChar.getClan() && cha.getPlayer().get_Bb()))) 
			{
                if (cha.isServitor()) 
				{
                    final Player owner = cha.getPlayer();
                    if (owner.getClan() == activeChar.getClan()) 
					{
                        continue;
                    }
                    return cha;
                }
                else 
				{
                    if (cha.isBoss()) 
					{
                        continue;
                    }
                    if (cha instanceof TreasureChestInstance) 
					{
                        continue;
                    }
                    if (cha.isPlayer() && isPriest(cha.getPlayer()))
					{
                        return cha;
                    }
                    if (priestTarget != null)
					{
                        continue;
                    }
                    priestTarget = cha;
                }
            }
        }
        return priestTarget;
    }
    
    public void PVPLogic(Player player) 
	{
        if (player.isDead()) 
		{
            handlePlayerDeath();
            return;
        }
        final Creature target = getRndTarget(player);
        if (target == null || target.isDead()) 
		{
            followClanLeader(player);
            return;
        }
        if (target.isPlayer() && target.getPvpFlag() < 1) 
		{
            ((Player)target).setPvpFlag(1);
        }
        player.setTarget(target);
        final int attackRange = player.getPhysicalAttackRange();
        final boolean isInRange = player.getDistance(target) <= attackRange;
        if (player.isMageClass() || isArcher(player)) 
		{
            if (isInRange) 
			{
                if (shouldAttackImmediately(target)) 
				{
                    attack(target);
                }
                else 
				{
                    attack_RnuOff(target);
                }
            }
            else if (prepareAttack(target))
			{
                attack(target);
            }
            else 
			{
                moveToClanLeader(player);
            }
        }
        else if (!isInRange) 
		{
            if (shouldAttackImmediately(target)) 
			{
                attack(target);
            }
            else 
			{
                attack_RnuOff(target);
            }
        }
        else 
		{
            attack(target);
        }
    }
    
    private boolean shouldAttackImmediately(Creature target) 
	{
        return target.getCurrentHp() < target.getMaxHp() * 0.8 || target.getCurrentCp() < target.getMaxCp() * 0.6;
    }
    
    private void moveToClanLeader(Player player) 
	{
        final Player leader = getClanLeader(player);
        if (leader != null) 
		{
            player.moveToLocation(leader.getLocRnd(), 100, true);
        }
    }
    
    protected void attack_RnuOff(Creature target) 
	{
        final Player player = getActor();
        if (Rnd.chance(30)) 
		{
            this.attack(target);
            if (Rnd.chance(30)) 
			{
                player.abortAttack(true, false);
                tryRunOff(target);
            }
        }
        else 
		{
            attack_RnuOff(target);
        }
    }
    
    protected void handlePlayerDeath() 
	{
        synchronized (this) 
		{
            final Player player = getActor();
            boolean flag = false;
            if (player.isAlikeDead()) 
			{
                final List<Creature> chas = World.getAroundCharacters(player, 5000, 200);
                for (final Creature cha : chas) 
				{
                    if (cha != null && !cha.isAlikeDead() && cha.isPlayer() && cha.getClan() == player.getClan()) 
					{
                        flag = true;
                    }
                }
                if (!flag) 
				{
                    player.set_Bb(false);
                    VarPublic.setBb_death(true);
                }
            }
        }
    }
    
    @Override
    protected boolean tryRunOff(final Creature target) 
	{
        if (target.isAlikeDead()) 
		{
            return false;
        }
        final Player player = getActor();
        if ((player.getPhysicalAttackRange() > 100 || player.isMageClass() || isPriest(player) || isArcher(player)) && player.getDistance(target) <= 2000.0 && !player.isMoving) 
		{
            int posX = player.getX();
            int posY = player.getY();
            int posZ = player.getZ();
            final int old_posX = posX;
            final int old_posY = posY;
            final int old_posZ = posZ;
            final int signx = (posX < target.getX()) ? -1 : 1;
            final int signy = (posY < target.getY()) ? -1 : 1;
            final int range = Math.max((int)(player.getPhysicalAttackRange() * 0.9), 400);
            posX += signx * range;
            posY += signy * range;
            posZ = GeoEngine.getHeight(posX, posY, posZ, player.getGeoIndex());
            if (GeoEngine.canMoveToCoord(old_posX, old_posY, old_posZ, posX, posY, posZ, player.getGeoIndex())) 
			{
                player.abortAttack(true, false);
                if (player.moveToLocation(Location.findAroundPosition(posX, posY, posZ, 0, 0, player.getGeoIndex()), 0, true)) 
				{
                    return true;
                }
            }
        }
        return false;
    }
    
    protected Player getClanLeader(Player player) 
	{
        return player.getClan().getLeader().getPlayer();
    }
    
    @Override
    protected boolean prepareAttack(Creature target) 
	{
        final Player player = getActor();
        if (player.getDistance(target) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex())) 
		{
            return false;
        }
        if (Rnd.chance(50)) 
		{
            final int distanceToTarget = (int)player.getDistance(target);
            final List<Creature> neighbor = target.getAroundCharacters(distanceToTarget, 250);
            if (neighbor.size() > 5) 
			{
                return false;
            }
        }
        if (Rnd.chance(80)) {
            if (player.getClassId().isOfRace(Race.ORC) || !player.isMageClass()) 
			{
                player.moveToLocation(Location.findAroundPosition(target, 80, 180), 0, true);
            }
            else 
			{
                player.moveToLocation(Location.findAroundPosition(target, 160, 360), 0, true);
            }
            player.setTarget(target);
            return true;
        }
        return false;
    }
    
    private void test() 
	{
    }
}
