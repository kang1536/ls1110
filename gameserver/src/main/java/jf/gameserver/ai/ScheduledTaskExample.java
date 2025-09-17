package jf.gameserver.ai;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.Hero;

public class ScheduledTaskExample 
{
    private static final int REWARD_DELAY = 10;
    private static final int NOT_REWARD_AFK_DELAY = 10;

    public static void start() 
	{
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        Runnable task = () -> 
		{
            Iterable<Player> playersIterable = GameObjectsStorage.getAllPlayersForIterate();
            List<Player> players = StreamSupport.stream(playersIterable.spliterator(), false).collect(Collectors.toList());
            Collections.shuffle(players);
            for (Player player : players) 
			{
                if (player != null && player.isFakePlayer() && player.getLevel() >= 76 && Hero.getInstance().isInactiveHero(player.getObjectId())) 
				{
                    Hero.getInstance().activateHero(player);
                }
            }
            System.out.println("任务在 " + System.currentTimeMillis() + " 运行,只运行一次即可");
            scheduler.shutdown();
        };
        scheduler.scheduleAtFixedRate(task, 10L, 10L, TimeUnit.SECONDS);
    }
}
