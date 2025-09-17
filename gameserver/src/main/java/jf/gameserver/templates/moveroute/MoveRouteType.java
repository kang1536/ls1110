package jf.gameserver.templates.moveroute;

/**
 * @author Urban 
 * @date 2:50:25 25 июл. 2017 г.
 */

public enum MoveRouteType
{
	LOOP, // после окончания маршрута сразу же начинает его с начала
	CIRCLE, // после окончания маршрута возвращается по нему же в обратную сторону
	ONCE, // после окончания маршрута удаляется и запускается респавн
	RANDOM; // следующая точка маршрута выбирается случайно
	
	private MoveRouteType() {}
}
