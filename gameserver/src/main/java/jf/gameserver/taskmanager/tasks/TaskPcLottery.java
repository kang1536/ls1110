package jf.gameserver.taskmanager.tasks;

import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.taskmanager.Task;
import jf.gameserver.taskmanager.TaskManager;
import jf.gameserver.taskmanager.TaskManager.ExecutedTask;
import jf.gameserver.taskmanager.TaskTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TaskPcLottery extends Task
{
	private static final Logger _log = LoggerFactory.getLogger(TaskPcLottery.class);
	private static final String NAME = "pc_lottery";

	@Override
	public String getName()
	{
		return NAME;
	}

	@Override
	public void onTimeElapsed(ExecutedTask task)
	{
		_log.info("Pc Lottery Task: launched.");
		for(Player player : GameObjectsStorage.getAllPlayersForIterate())
		{
			if(player.getVar("pc_lottery") == null)
			{
			    continue;
			}
			player.unsetVar("pc_lottery");
		}

		_log.info("Pc Lottery Task: completed.");
	}

	@Override
	public void initializate()
	{
		TaskManager.addUniqueTask(NAME, TaskTypes.TYPE_GLOBAL_TASK, "1", "06:30:00", "");
	}
}
