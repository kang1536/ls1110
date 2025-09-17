package jf.gameserver.ai;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.Future;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


import jf.commons.util.Rnd;
import jf.gameserver.data.BuffereReaderFile;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.model.CommandChannel;
import jf.gameserver.model.Creature;
import jf.gameserver.model.entity.residence.Castle;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.World;
import jf.gameserver.model.Zone;
import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.entity.events.impl.SiegeEvent;
import jf.gameserver.model.entity.events.objects.SiegeClanObject;
import jf.gameserver.model.instances.DoorInstance;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.network.l2.s2c.Revive;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.fakeplayer.FakePlayerAITemplate;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.utils.FakePlayerUtils;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.NpcUtils;


public class SiegeWarAI extends FakeAI
{
    private final Player player = getActor();
    private final List<Location> traversedLocations = new ArrayList<Location>();
    private Player leader;
    private int _ActionTryCount;
    private int _castleId;
    private List<Location> locations;
    private int radius;
    private int height;
    private boolean NPC_flag = false;
    private boolean isSealing;
    private Creature seal;
    private NpcInstance defendersMonster;
    private Future<?> _reviveTask;
    private Future<?> _de_reviveTask;
    private int _moving_Attempts;
    
    public SiegeWarAI(final Player player, final FakePlayerAITemplate aiTemplate) throws IOException 
	{
        super(player, aiTemplate);      
    }
    
    private Location getDoorLoc(final DoorInstance door) 
	{
        return GeoEngine.moveCheckForAI(player.getLoc(), door.getLoc(), player.getGeoIndex());
    }
    
    public boolean siegeWar() {
        if (!player.isInZone(Zone.ZoneType.SIEGE)) 
		{
            return false;
        }
        if (player.is_siegeAttDef() == 0) 
		{
            return false;
        }
        if (!player.isFakePlayer()) 
		{
            return false;
        }
        if (leader == null) 
		{
            final Clan clan = player.getClan();
            if (clan == null) 
			{
                return false;
            }
            final UnitMember unitMember = clan.getLeader();
            if (unitMember != null) 
			{
                leader = unitMember.getPlayer();
            }
        }
		
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }
        if (player.isSitting()) 
		{
            player.standUp();
        }
        if (Rnd.chance(1)) 
		{
            FakePlayerUtils.writeSiegeWarChat(this);
        }
        final CastleSiegeEvent _siegeEvent = player.getEvent(CastleSiegeEvent.class);
        if (_siegeEvent != null) 
		{
            final Clan oldOwnerClan = (_siegeEvent).getResidence().getOwner();
            if (oldOwnerClan != null) 
			{
                if (player.is_siegeAttDef() == 1) 
				{
                    attackerAction();
                }
                if (player.is_siegeAttDef() == 2) 
				{
                    defendersAction();
                }
            }
            else 
			{
                attacksNpc();
            }
        }
        return true;
    }
    
    private void defendersAction() 
	{
        if (!player.is_Defenders_flag()) 
		{
            attackOrDefense(player);
            if (read_attack_defenders("data\\fake_players\\defenders")) 
			{
                return;
            }
            radius = 2000;
            height = 500;
            player.set_Defenders_flag(true);
            _reviveTask = null;
            traversedLocations.clear();
            if (player.isAlikeDead()) 
			{
                revive();
            }
        }
        if (!player.isAlikeDead()) 
		{
            defendersAI();
            return;
        }
        if (defendersMonster != null && !defendersMonster.isAlikeDead()) 
		{
            handlePlayerDeath(true);
            return;
        }
        handlePlayerDeath(false);
    }
    
    private void defendersAI() 
	{
        final Creature currentTarget = (Creature)player.getTarget();
        if (currentTarget != null) 
		{
            if (!currentTarget.isAlikeDead()) 
			{
                attack(currentTarget);
                return;
            }
            if (defendersMonster != null) 
			{
                defendersMonster.deleteMe();
                defendersMonster = null;
            }
        }
        if (defendersMonster != null && defendersMonster.isAlikeDead()) 
		{
            defendersMonster.deleteMe();
            defendersMonster = null;
        }
        if (!player.isInRange(locations.get(0), 1000L) && !player.isMoving) 
		{
            player.moveToLocation(locations.get(0).getRandomLoc(player.getReflectionId()), 100, true);
        }
        final Creature target = getChar(player, radius, height);
        if (target != null) 
		{
            attack(target);
            if (defendersMonster == null && Rnd.chance(0.08)) 
			{
                defendersMonster = NpcUtils.spawnSingle(Rnd.get(54000, 54001), player.getLoc());
            }
        }
        else if (Rnd.chance(15) && !player.isMoving) 
		{
            player.moveToLocation(player.getLocRandom(), 100, true);
        }
    }
    
    private void attackerAction() 
	{
        if (!player.is_Attacker_flag()) 
		{
            attackOrDefense(player);
            if (read_attack_defenders("data\\fake_players\\attackers")) {
                return;
            }
            radius = 450;
            height = 20;
            player.set_Attacker_flag(true);
            _reviveTask = null;
            traversedLocations.clear();
            if (player.isAlikeDead()) 
			{
                revive();
            }
        }
        if (player.isDead() && player.isFakePlayer()) 
		{
            handlePlayerDeath(false);
            return;
        }
        if (!player.isClanLeader() || !isSealing) 
		{
            final Creature leaderTarget = (Creature)leader.getTarget();
            if (leaderTarget != null && !leaderTarget.isAlikeDead()) 
			{
                if (!leader.isFakePlayer() && leaderTarget.isDoor() && player.getRealDistance3D(leader) < 150.0) 
				{
                    moveNearTheDoorAndAttack(leaderTarget);
                    return;
                }
                if (player.getRealDistance3D(leader) < 200.0 && isQualified(leaderTarget) && Rnd.chance(85)) 
				{
                    attack(leaderTarget);
                    return;
                }
            }
            attackAI();
            return;
        }
        if (!player.isInRange(seal.getLoc(), 500L)) 
		{
            isSealing = false;
            seal = null;
            return;
        }
        if (!player.isCastingNow()) 
		{
            SealingSkill(seal);
        }
    }
    
    public void attackAI() 
	{
        if (player.isDead()) 
		{
            handlePlayerDeath(false);
            return;
        }
        final Creature currentTarget = (Creature)player.getTarget();
        if (isQualified(currentTarget)) 
		{
            attack(currentTarget);
            return;
        }
        final Creature target = getChar(player, radius, height);
        if (target != null) 
		{
            if (target.isDoor()) 
			{
                if (target.getMaxHp() > 8140000) 
				{
                    target.setCurrentHp(1000.0, true);
                }
                moveNearTheDoorAndAttack(target);
                return;
            }
            attack(target);
        }
        else 
		{
            if (locations.isEmpty() && !player.isClanLeader()) 
			{
                if (Rnd.chance(10) && !player.isMoving) 
				{
                    player.moveToLocation(player.getLocRandom(-200, 200), 0, true);
                }
                return;
            }
            final Location loc = locations.get(0);
            if (!player.isMoving) 
			{
                player.moveToLocation(loc, 0, true);
                _moving_Attempts++;
                if (_moving_Attempts > 80) 
				{
                    player.teleToLocation(loc);
                    _moving_Attempts = 0;
                }
                radius = 100;
                height = 80;
            }
            if (player.isInRange(loc, 5L)) 
			{
                final int index = locations.indexOf(loc);
                if (index != -1) 
				{
                    final Set<Location> tempSet = new HashSet<Location>(traversedLocations);
                    if (!tempSet.contains(loc)) 
					{
                        traversedLocations.add(loc);
                    }
                    locations.remove(index);
                    _moving_Attempts = 0;
                }
                radius = 450;
                height = 100;
            }
            if (locations.size() == 1) 
			{
                if (!player.isClanLeader()) 
				{
                    radius = 2000;
                    height = 250;
                }
                locations.clear();
                Artefact();
            }
        }
    }
    
    private void Artefact() 
	{
        if (player.isClanLeader()) 
		{
            for (final Creature cha : World.getAroundCharacters(player, 1000, 250)) 
			{
                if (Sealing(cha)) 
				{
                    break;
                }
            }
        }
    }
    
    private void SealingSkill(final Creature target) 
	{
        if (!player.isInRange(target, 85L) && !player.isMoving) 
		{
            player.moveToLocation(target.getLoc(), 0, true);
        }
        final Skill skill = SkillTable.getInstance().getInfo(246, 1);
        Cast(skill, target, false, false);
    }
    
    private boolean Sealing(final Creature cha) 
	{
        if (cha == null) 
		{
            return isSealing = false;
        }
        if (!cha.isArtefact()) 
		{
            return false;
        }
        isSealing = true;
        seal = cha;
        return true;
    }
    
    private void attacksNpc()
	{
        if (leader == null) 
		{
            return;
        }
        if (player.isClanLeader() && isSealing) 
		{
            if (!player.isCastingNow())
			{
                SealingSkill(seal);
            }
            return;
        }
        if (!NPC_flag) 
		{
            attackOrDefense(player);
            if (read_attack_defenders("data\\fake_players\\npcCastle")) 
			{
                return;
            }
            radius = 450;
            height = 20;
            NPC_flag = true;
        }
        final Creature leaderTarget = (Creature)leader.getTarget();
        if (!leader.isFakePlayer() && leaderTarget != null && !leaderTarget.isAlikeDead()) 
		{
            if (leaderTarget.isDoor() && player.getRealDistance3D(leader) < 150.0) 
			{
                moveNearTheDoorAndAttack(leaderTarget);
                return;
            }
            if (player.getRealDistance3D(leader) < 200.0 && Rnd.chance(10)) 
			{
                attack(leaderTarget);
                return;
            }
        }
        attackAI();
    }
    
    private boolean read_attack_defenders(final String castlePath) 
	{
        final List<String> filePaths = new ArrayList<String>();
        final File castle = new File(castlePath);
        if (!castle.isDirectory()) 
		{
 
            return true;
        }
        final File[] listOfFiles = castle.listFiles();
        if (listOfFiles != null) 
		{
            for (final File file : listOfFiles) 
			{
                if (file.isFile() && file.getName().startsWith(String.valueOf(_castleId))) 
				{
                    final String filePath = castlePath + "\\" + file.getName();
                    filePaths.add(filePath);
                }
            }
            locations = BuffereReaderFile.findLocations(Rnd.get(filePaths));
            return false;
        }

        return true;
    }
    
    private void moveNearTheDoorAndAttack(final Creature target) 
	{
        if (player.getRealDistance3D(target) >= player.getPhysicalAttackRange() + 10) 
		{
            final Location loc = getDoorLoc((DoorInstance)target);
            if (!player.moveToLocation(loc, 0, true)) 
			{
                if (_ActionTryCount < 20 && player.moveToLocation(leader.getLoc(), 0, true)) 
				{
                    _ActionTryCount++;
                }
                if (_ActionTryCount > 20) 
				{
                    player.teleToLocation(loc);
                }
            }
        }
        else 
		{
            clientStopMoving();
            attack(target);
            _ActionTryCount = 0;
        }
    }
    
    protected List<Creature> getCreaturesInRange(final Player activeChar, final int radius, final int height) 
	{
        final List<Creature> creatures = new ArrayList<Creature>();
        for (final Creature cha : World.getAroundCharacters(activeChar, radius, height)) 
		{
            if (isQualified(cha)) 
			{
                creatures.add(cha);
            }
        }
        return creatures;
    }
    
    private boolean isQualified(final Creature cha) 
	{
        if (cha == null) 
		{
            return false;
        }
        if (cha.isAlikeDead()) 
		{
            return false;
        }
        if (!GeoEngine.canSeeTarget(player, cha, false)) 
		{
            return false;
        }
        if (cha.isMonster() && player.is_siegeAttDef() == 2 && (cha.getNpcId() == 54000 || cha.getNpcId() == 54001)) 
		{
            return false;
        }
        if (cha.getPlayer() != null) 
		{
            final Player targetCha = cha.getPlayer();
            if (targetCha != null) 
			{
                final Party targetParty = targetCha.getParty();
                if (targetParty != null) 
				{
                    final Player leader = targetParty.getPartyLeader();
                    if (leader.is_siegeAttDef() == player.is_siegeAttDef()) 
					{
                        return false;
                    }
                    final CommandChannel Channel = targetParty.getCommandChannel();
                    if (Channel != null && Channel.getChannelLeader().is_siegeAttDef() == player.is_siegeAttDef()) 
					{
                        return false;
                    }
                }
                if (player.getClan() != null && targetCha.getClan() != null) 
				{
                    if (player.getClan() == targetCha.getClan()) 
					{
                        return false;
                    }
                    if (player.getEvent(CastleSiegeEvent.class).isAttackersInAlly()) 
					{
                        if (player.is_siegeAttDef() == 1 && targetCha.is_siegeAttDef() == 1) 
						{
                            return false;
                        }
                    }
                    else 
					{
                        if (player.is_siegeAttDef() == 1 && targetCha.is_siegeAttDef() == 1) 
						{
                            if (player.getClan().getLeader().getPlayer().isFakePlayer() && targetCha.getClan().getLeader().getPlayer().isFakePlayer()) 
							{
                                return false;
                            }
                            if (!player.getClan().getLeader().getPlayer().isFakePlayer() && !targetCha.getClan().getLeader().getPlayer().isFakePlayer()) 
							{
                                return false;
                            }
                        }
                        if (player.is_siegeAttDef() == 2 && targetCha.is_siegeAttDef() == 2) 
						{
                            return false;
                        }
                    }
                }
            }
            if (!cha.isVisible()) 
			{
                return false;
            }
        }
        if (cha.isServitor()) 
		{
            final Player owner = cha.getPlayer();
            if (player.isInSameClan(owner) || isAttackers(owner)) 
			{
                return false;
            }
        }
        if (cha.isDoor()) 
		{
            final DoorInstance door = (DoorInstance)cha;
            if (!door.isAttackable(player)) 
			{
                return false;
            }
        }
        return (!cha.isNpc() || !cha.isPeaceNpc()) && !cha.isInvul();
    }
    
    private boolean isAttackers(final Creature cha) 
	{
        final SiegeEvent<?, ?> cha_siegeEvent = cha.getEvent(SiegeEvent.class);
        final SiegeEvent<?, ?> player_siegeEvent = player.getEvent(SiegeEvent.class);
        return cha_siegeEvent != null && player_siegeEvent != null && ((cha_siegeEvent.getSiegeClan("attackers", cha.getClan()) != null && player_siegeEvent.getSiegeClan("attackers", player.getClan()) != null) || (cha_siegeEvent.getSiegeClan("defenders", cha.getClan()) != null && player_siegeEvent.getSiegeClan("defenders", player.getClan()) != null));
    }
    
    public Creature getChar1(final Player activeChar, final int radius, final int height) 
	{
        Creature nearestTarget = null;
        final List<Creature> creaturesInRange = getCreaturesInRange(activeChar, radius, height);
        for (final Creature creature : creaturesInRange) 
		{
            final Player playerCreature = creature.getPlayer();
            if (playerCreature != null && playerCreature.isClanLeader() && playerCreature != activeChar && playerCreature != activeChar.getClan().getLeader().getPlayer() && activeChar.isInRange(playerCreature.getLoc(), 500L) && GeoEngine.canSeeTarget(activeChar, playerCreature, false) && !activeChar.getEvent(CastleSiegeEvent.class).isAttackersInAlly()) 
			{
                return playerCreature;
            }
            if (playerCreature == null || (nearestTarget != null && activeChar.getDistance3D(creature) >= activeChar.getDistance3D(nearestTarget))) 
			{
                continue;
            }
            nearestTarget = creature;
        }
        if (nearestTarget != null && nearestTarget != activeChar.getTarget()) 
		{
            return nearestTarget;
        }
        return null;
    }
    
    public Creature getChar(final Player activeChar, final int radius, final int height) 
	{
        Creature nearest_target = null;
        final List<Creature> creatures = getCreaturesInRange(activeChar, radius, height);
        for (final Creature cha : creatures) 
		{
            if (nearest_target == null || player.getDistance3D(cha) < player.getDistance3D(nearest_target)) 
			{
                nearest_target = cha;
            }
        }
        if (nearest_target != null && player.getTarget() != nearest_target) 
		{
            return nearest_target;
        }
        return null;
    }
    
    public int attackOrDefense(final Player activeChar) 
	{
        final SiegeEvent<?, ?> _siegeEvent = activeChar.getEvent(SiegeEvent.class);
        if (_siegeEvent != null) 
		{
            if (_siegeEvent.getSiegeClan("defenders", activeChar.getClan()) != null) 
			{
                _castleId = _siegeEvent.getId();
                return 2;
            }
            if (_siegeEvent.getSiegeClan("attackers", activeChar.getClan()) != null) 
			{
                _castleId = _siegeEvent.getId();
                return 1;
            }
        }
        return -1;
    }
    
    protected void handlePlayerDeath(final boolean MonsterAlive) 
	{
        if (MonsterAlive) 
		{
            revive();
            player.teleToLocation(defendersMonster.getLoc().getRandomLoc(defendersMonster.getReflectionId()));
        }
        int aliveClanMembersCount = 0;
        if (!player.isClanLeader()) 
		{
            final List<Creature> chas = World.getAroundCharacters(player, 600, 100);
            for (final Creature cha : chas) 
			{
                if (cha != null && !cha.isAlikeDead() && cha.isPlayer() && cha.getClan() == player.getClan()) 
				{
                   aliveClanMembersCount++;
                }
            }
        }
        final int aOrd = player.is_siegeAttDef();
        if (aOrd != 1) 
		{
            if (aOrd == 2 && aliveClanMembersCount < 1) 
			{
                if (!locations.isEmpty() && locations.size() > 1) 
				{
                    locations.remove(locations.get(0));
                    player.teleToLocation(locations.get(0));
                    revive();
                }
                if (locations.size() == 1) 
				{
                    if (_de_reviveTask != null && !_de_reviveTask.isDone()) 
					{
                        return;
                    }
                    if (_de_reviveTask != null && _de_reviveTask.isDone()) 
					{
                        _de_reviveTask = null;
                    }
                    _de_reviveTask = ThreadPoolManager.getInstance().schedule(new de_reviveTask(), 20000L);
                }
            }
            return;
        }
        if (_reviveTask != null && !_reviveTask.isDone()) 
		{
            return;
        }
        if (_reviveTask != null && _reviveTask.isDone()) 
		{
            _reviveTask = null;
        }
        attackOrDefense(player);
        if (read_attack_defenders("data\\fake_players\\attackers")) 
		{
            return;
        }
        if (!traversedLocations.isEmpty()) 
		{
            final Location rndLoc = Rnd.get(traversedLocations);
            int index = locations.indexOf(rndLoc);
            if (index == -1) {
                index = Rnd.get(0, 1);
            }
            locations.subList(0, index).clear();
        }
        if (!player.isClanLeader() && aliveClanMembersCount < 1)
		{
            _reviveTask = ThreadPoolManager.getInstance().schedule(new reviveTask(), Rnd.get(15000, 20000));
        }
        if (player.isClanLeader()) 
		{
            _reviveTask = ThreadPoolManager.getInstance().schedule(new reviveTask(), 2000L);
        }
    }
    
    public void revive() 
	{
        player.restoreExp();
        player.setCurrentHp(player.getMaxHp(), true);
        player.setCurrentCp(player.getMaxCp());
        buffPlayer(player);
        player.broadcastPacket(new Revive(player));
    }
    
    @Override
    public void attack(final Creature target) 
	{
        if (target == null) 
		{
            return;
        }
        if (Rnd.chance(30) && !target.isDoor() && !player.isMageClass() && player.isInRange(target, 80L) && !player.isMoving) 
		{
            player.abortAttack(true, false);
            player.moveToLocation(target.getLocRandom(-100, 100), 0, true);
            return;
        }
        super.attack(target);
    }
    
    protected boolean tryRunOff() 
	{
        final Creature target = (Creature)player.getTarget();
        if (target != null && !target.isAlikeDead() && !target.isDoor()) 
		{
            final Player player = getActor();
            if (!player.isMageClass() && player.getDistance(target) <= 100.0 && !player.isMoving && Rnd.chance(50)) 
			{
                int posX = player.getX();
                int posY = player.getY();
                int posZ = player.getZ();
                final int old_posX = posX;
                final int old_posY = posY;
                final int old_posZ = posZ;
                final int signx = (posX < target.getX()) ? -1 : 1;
                final int signy = (posY < target.getY()) ? -1 : 1;
                final int range = Rnd.get(80, 100);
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
        }
        return false;
    }
    
    protected boolean ChannelAttack(final Creature target) 
	{
        final Player CurrentPlayer = target.getPlayer();
        if (CurrentPlayer != null && CurrentPlayer.isInParty()) 
		{
            if (CurrentPlayer.getParty().getPartyLeader().is_siegeAttDef() == player.is_siegeAttDef()) 
			{
                return true;
            }
            final CommandChannel Channel = CurrentPlayer.getParty().getCommandChannel();
            if (Channel != null && Channel.getChannelLeader().is_siegeAttDef() == player.is_siegeAttDef()) 
			{
                return true;
            }
        }
        return false;
    }
    
    private class reviveTask implements Runnable
    {
        @Override
        public void run() 
		{
            revive();
            player.teleToLocation(locations.get(0).rnd(-200, 200, false));
        }
    }
    
    private class de_reviveTask implements Runnable
    {
        @Override
        public void run() 
		{
           player.teleToLocation(player.getLocRandom(-100, 100));
           revive();
        }
    }
}
