package com.mibondimgp.app.domain.routing

import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.RouteTrack
import java.util.PriorityQueue
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Nodo de parada dentro del grafo ponderado de transporte.
data class StopNode(
    val id: Int,
    val lineCode: String,
    val lineName: String,
    val branchId: String,
    val branchName: String,
    val colorHex: Long,
    val lat: Double,
    val lon: Double,
    val label: String
)

// Arista dirigida del grafo (tramo en colectivo o transbordo a pie).
data class GraphEdge(
    val fromId: Int,
    val toId: Int,
    val weightMinutes: Double,
    val distanceMeters: Double,
    val lineCode: String,
    val lineName: String,
    val branchName: String,
    val colorHex: Long,
    val isTransfer: Boolean,
    val segmentPoints: List<RoutePoint>
)

// Tramo agrupado por línea dentro de una sugerencia de viaje.
data class RouteLeg(
    val lineCode: String,
    val lineName: String,
    val branchName: String,
    val colorHex: Long,
    val boardStopName: String,
    val alightStopName: String,
    val stopCount: Int,
    val estimatedMinutes: Int,
    val segmentPoints: List<RoutePoint>
)

// Resultado óptimo devuelto por el motor de ruteo A -> B.
data class ConnectionPlan(
    val legs: List<RouteLeg>,
    val transfersCount: Int,
    val originWalkMeters: Int,
    val destinationWalkMeters: Int,
    val totalMinutes: Int,
    val boardStop: StopNode,
    val alightStop: StopNode
)

// Grafo cacheable
data class TransitNetworkGraph(
    val nodes: List<StopNode>,
    val adjacency: Map<Int, List<GraphEdge>>,
    val mstEdges: List<GraphEdge>,
    val componentOfNode: IntArray
)

class DisjointSet(size: Int) {
    private val parent = IntArray(size) { it }
    private val rank = IntArray(size)

    fun find(x: Int): Int {
        var root = x
        while (parent[root] != root) {
            parent[root] = parent[parent[root]]
            root = parent[root]
        }
        return root
    }

    fun union(a: Int, b: Int): Boolean {
        val ra = find(a)
        val rb = find(b)
        if (ra == rb) return false
        when {
            rank[ra] < rank[rb] -> parent[ra] = rb
            rank[ra] > rank[rb] -> parent[rb] = ra
            else -> {
                parent[rb] = ra
                rank[ra]++
            }
        }
        return true
    }
}

// Motor de grafos (Kruskal y Dijkstra)
object TransitGraphRouter {

    fun buildGraph(
        lines: List<BusLine>,
        tracksByLineCode: Map<String, RouteTrack>
    ): TransitNetworkGraph {
        val lineMap = lines.associateBy { it.code }
        val nodes = mutableListOf<StopNode>()
        val adjacency = mutableMapOf<Int, MutableList<GraphEdge>>()
        val allEdges = mutableListOf<GraphEdge>()

        for ((lineCode, track) in tracksByLineCode) {
            val line = lineMap[lineCode]
            val lineName = line?.name ?: "Línea $lineCode"
            val fallbackColor = line?.colorHex ?: AppConstants.Defaults.FALLBACK_COLOR_HEX

            for (branch in track.branches) {
                val rawPoints = branch.points.ifEmpty { branch.stops }
                if (rawPoints.size < 2) continue

                val sampledIndices = sampleBranchNodeIndices(rawPoints)
                if (sampledIndices.size < 2) continue

                val branchNodeIds = mutableListOf<Int>()
                val pointIndices = mutableListOf<Int>()

                sampledIndices.forEachIndexed { orderIdx, ptIdx ->
                    val pt = rawPoints[ptIdx]
                    val nodeId = nodes.size
                    val label = pt.label?.takeIf { it.isNotBlank() } ?: "Parada ${orderIdx + 1}"
                    nodes.add(
                        StopNode(
                            id = nodeId,
                            lineCode = lineCode,
                            lineName = lineName,
                            branchId = "${lineCode}_${branch.id}",
                            branchName = branch.name,
                            colorHex = if (branch.colorHex != 0L) branch.colorHex else fallbackColor,
                            lat = pt.lat,
                            lon = pt.lon,
                            label = label
                        )
                    )
                    branchNodeIds.add(nodeId)
                    pointIndices.add(ptIdx)
                }

                for (i in 0 until branchNodeIds.size - 1) {
                    val u = branchNodeIds[i]
                    val v = branchNodeIds[i + 1]
                    val uNode = nodes[u]
                    val vNode = nodes[v]
                    val dist = haversineMeters(uNode.lat, uNode.lon, vNode.lat, vNode.lon)
                    val travelMinutes = (dist / AppConstants.Routing.URBAN_BUS_SPEED_MPS) / 60.0 +
                        AppConstants.Routing.STOP_DWELL_MINUTES
                    val startIdx = pointIndices[i]
                    val endIdx = pointIndices[i + 1]
                    val segment = if (endIdx >= startIdx) {
                        rawPoints.subList(startIdx, (endIdx + 1).coerceAtMost(rawPoints.size))
                    } else {
                        listOf(
                            RoutePoint(uNode.lat, uNode.lon),
                            RoutePoint(vNode.lat, vNode.lon)
                        )
                    }
                    val edge = GraphEdge(
                        fromId = u,
                        toId = v,
                        weightMinutes = travelMinutes.coerceAtLeast(0.2),
                        distanceMeters = dist,
                        lineCode = lineCode,
                        lineName = lineName,
                        branchName = branch.name,
                        colorHex = uNode.colorHex,
                        isTransfer = false,
                        segmentPoints = segment
                    )
                    adjacency.getOrPut(u) { mutableListOf() }.add(edge)
                    allEdges.add(edge)
                }
            }
        }

        val cellSize = 0.002 // no magic value
        val spatialGrid = mutableMapOf<Pair<Int, Int>, MutableList<StopNode>>()
        for (node in nodes) {
            val cell = (node.lat / cellSize).toInt() to (node.lon / cellSize).toInt()
            spatialGrid.getOrPut(cell) { mutableListOf() }.add(node)
        }

        for (u in nodes) {
            val cx = (u.lat / cellSize).toInt()
            val cy = (u.lon / cellSize).toInt()
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val candidates = spatialGrid[cx + dx to cy + dy] ?: continue
                    for (v in candidates) {
                        if (u.id == v.id || u.branchId == v.branchId) continue
                        val dist = haversineMeters(u.lat, u.lon, v.lat, v.lon)
                        if (dist <= AppConstants.Routing.MAX_TRANSFER_DISTANCE_METERS) {
                            val walkMin = (dist / AppConstants.Routing.WALKING_SPEED_MPS) / 60.0
                            val edge = GraphEdge(
                                fromId = u.id,
                                toId = v.id,
                                weightMinutes = AppConstants.Routing.TRANSFER_PENALTY_MINUTES + walkMin,
                                distanceMeters = dist,
                                lineCode = v.lineCode,
                                lineName = v.lineName,
                                branchName = v.branchName,
                                colorHex = v.colorHex,
                                isTransfer = true,
                                segmentPoints = listOf(
                                    RoutePoint(u.lat, u.lon),
                                    RoutePoint(v.lat, v.lon)
                                )
                            )
                            adjacency.getOrPut(u.id) { mutableListOf() }.add(edge)
                            allEdges.add(edge)
                        }
                    }
                }
            }
        }

        val ds = DisjointSet(nodes.size)
        val mstEdges = mutableListOf<GraphEdge>()
        val sortedEdges = allEdges.sortedBy { it.weightMinutes }
        for (edge in sortedEdges) {
            if (ds.union(edge.fromId, edge.toId)) {
                mstEdges.add(edge)
            }
        }

        val components = IntArray(nodes.size) { ds.find(it) }
        return TransitNetworkGraph(
            nodes = nodes,
            adjacency = adjacency,
            mstEdges = mstEdges,
            componentOfNode = components
        )
    }

    fun findOptimalConnection(
        graph: TransitNetworkGraph,
        originLat: Double,
        originLon: Double,
        destLat: Double,
        destLon: Double,
        maxWalkRadiusMeters: Double = AppConstants.Routing.MAX_WALK_RADIUS_METERS,
        maxTransfers: Int = AppConstants.Routing.MAX_TRANSFERS
    ): ConnectionPlan? {
        if (graph.nodes.isEmpty()) return null

        val originCandidates = graph.nodes.mapNotNull { node ->
            val d = haversineMeters(originLat, originLon, node.lat, node.lon)
            if (d <= maxWalkRadiusMeters) node to d else null
        }
        val destCandidates = graph.nodes.mapNotNull { node ->
            val d = haversineMeters(destLat, destLon, node.lat, node.lon)
            if (d <= maxWalkRadiusMeters) node to d else null
        }
        if (originCandidates.isEmpty() || destCandidates.isEmpty()) return null

        val destComponents = destCandidates.map { graph.componentOfNode[it.first.id] }.toSet()
        val hasConnectedPair = originCandidates.any { graph.componentOfNode[it.first.id] in destComponents }
        if (!hasConnectedPair) return null

        val destDistById = destCandidates.associate { it.first.id to it.second }
        val originDistById = originCandidates.associate { it.first.id to it.second }

        data class State(
            val nodeId: Int,
            val transfers: Int,
            val costMinutes: Double
        ) : Comparable<State> {
            override fun compareTo(other: State): Int = costMinutes.compareTo(other.costMinutes)
        }

        data class PrevStep(
            val prevNodeId: Int,
            val prevTransfers: Int,
            val edge: GraphEdge
        )

        val bestCost = mutableMapOf<Pair<Int, Int>, Double>()
        val prevMap = mutableMapOf<Pair<Int, Int>, PrevStep>()
        val pq = PriorityQueue<State>()

        for ((node, walkMeters) in originCandidates) {
            val initWalkMin = (walkMeters / AppConstants.Routing.WALKING_SPEED_MPS) / 60.0
            val key = node.id to 0
            if (initWalkMin < (bestCost[key] ?: Double.MAX_VALUE)) {
                bestCost[key] = initWalkMin
                pq.add(State(node.id, 0, initWalkMin))
            }
        }

        var bestGoalKey: Pair<Int, Int>? = null
        var bestTotalCost = Double.MAX_VALUE

        while (pq.isNotEmpty()) {
            val cur = pq.poll() ?: break
            val curKey = cur.nodeId to cur.transfers
            if (cur.costMinutes > (bestCost[curKey] ?: Double.MAX_VALUE)) continue
            if (cur.costMinutes >= bestTotalCost) break

            val destWalkMeters = destDistById[cur.nodeId]
            if (destWalkMeters != null && prevMap.containsKey(curKey)) {
                val destWalkMin = (destWalkMeters / AppConstants.Routing.WALKING_SPEED_MPS) / 60.0
                val candidateTotal = cur.costMinutes + destWalkMin
                if (candidateTotal < bestTotalCost) {
                    bestTotalCost = candidateTotal
                    bestGoalKey = curKey
                }
            }

            val neighbors = graph.adjacency[cur.nodeId].orEmpty()
            for (edge in neighbors) {
                val nextTransfers = cur.transfers + if (edge.isTransfer) 1 else 0
                if (nextTransfers > maxTransfers) continue
                val nextCost = cur.costMinutes + edge.weightMinutes
                val nextKey = edge.toId to nextTransfers
                if (nextCost < (bestCost[nextKey] ?: Double.MAX_VALUE)) {
                    bestCost[nextKey] = nextCost
                    prevMap[nextKey] = PrevStep(cur.nodeId, cur.transfers, edge)
                    pq.add(State(edge.toId, nextTransfers, nextCost))
                }
            }
        }

        val goalKey = bestGoalKey ?: return null
        val pathEdges = mutableListOf<GraphEdge>()
        var cursor: Pair<Int, Int>? = goalKey
        while (cursor != null) {
            val step = prevMap[cursor] ?: break
            pathEdges.add(step.edge)
            cursor = step.prevNodeId to step.prevTransfers
        }
        pathEdges.reverse()
        if (pathEdges.isEmpty()) return null

        val busEdges = pathEdges.filter { !it.isTransfer }
        if (busEdges.isEmpty()) return null

        val legs = mutableListOf<RouteLeg>()
        var currentRun = mutableListOf<GraphEdge>()
        for (edge in pathEdges) {
            if (edge.isTransfer) {
                if (currentRun.isNotEmpty()) {
                    legs.add(buildLeg(graph.nodes, currentRun))
                    currentRun = mutableListOf()
                }
            } else {
                if (currentRun.isNotEmpty() &&
                    (currentRun.last().lineCode != edge.lineCode || currentRun.last().branchName != edge.branchName)
                ) {
                    legs.add(buildLeg(graph.nodes, currentRun))
                    currentRun = mutableListOf()
                }
                currentRun.add(edge)
            }
        }
        if (currentRun.isNotEmpty()) {
            legs.add(buildLeg(graph.nodes, currentRun))
        }
        if (legs.isEmpty()) return null

        val firstBoardNode = graph.nodes[pathEdges.first().fromId]
        val lastAlightNode = graph.nodes[pathEdges.last().toId]
        val originWalk = (originDistById[firstBoardNode.id] ?: 0.0).roundToInt()
        val destWalk = (destDistById[lastAlightNode.id] ?: 0.0).roundToInt()

        return ConnectionPlan(
            legs = legs,
            transfersCount = (legs.size - 1).coerceAtLeast(0),
            originWalkMeters = originWalk,
            destinationWalkMeters = destWalk,
            totalMinutes = bestTotalCost.roundToInt().coerceAtLeast(1),
            boardStop = firstBoardNode,
            alightStop = lastAlightNode
        )
    }

    private fun buildLeg(nodes: List<StopNode>, run: List<GraphEdge>): RouteLeg {
        val first = run.first()
        val last = run.last()
        val boardNode = nodes[first.fromId]
        val alightNode = nodes[last.toId]
        val combinedPoints = mutableListOf<RoutePoint>()
        for (edge in run) {
            for (pt in edge.segmentPoints) {
                val tail = combinedPoints.lastOrNull()
                if (tail == null || tail.lat != pt.lat || tail.lon != pt.lon) {
                    combinedPoints.add(pt)
                }
            }
        }
        return RouteLeg(
            lineCode = first.lineCode,
            lineName = first.lineName,
            branchName = first.branchName,
            colorHex = first.colorHex,
            boardStopName = boardNode.label,
            alightStopName = alightNode.label,
            stopCount = run.size,
            estimatedMinutes = run.sumOf { it.weightMinutes }.roundToInt().coerceAtLeast(1),
            segmentPoints = combinedPoints
        )
    }

    private const val NODE_SAMPLE_SPACING_METERS = 200.0

    private fun sampleBranchNodeIndices(points: List<RoutePoint>): List<Int> {
        if (points.size <= 2) return points.indices.toList()
        val selected = mutableListOf(0)
        var lastPt = points.first()
        for (i in 1 until points.lastIndex) {
            val pt = points[i]
            val dist = haversineMeters(lastPt.lat, lastPt.lon, pt.lat, pt.lon)
            if (pt.isStop || dist >= NODE_SAMPLE_SPACING_METERS) {
                selected.add(i)
                lastPt = pt
            }
        }
        if (selected.last() != points.lastIndex) {
            selected.add(points.lastIndex)
        }
        return selected
    }

    private fun findClosestPointIndex(points: List<RoutePoint>, lat: Double, lon: Double): Int {
        if (points.isEmpty()) return 0
        var bestIdx = 0
        var bestDist = Double.MAX_VALUE
        points.forEachIndexed { idx, pt ->
            val d = haversineMeters(pt.lat, pt.lon, lat, lon)
            if (d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return AppConstants.Routing.EARTH_RADIUS_METERS * c
    }
}
