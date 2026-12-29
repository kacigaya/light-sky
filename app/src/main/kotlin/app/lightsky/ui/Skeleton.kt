@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import app.kit.ui.Bone
import app.kit.ui.Skeleton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lightsky.R

@Composable
private fun SkeletonCard(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.extraLarge, content: @Composable () -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, content = content)
}

@Composable
private fun LabelBone(width: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Bone(Modifier.size(20.dp))
        Bone(Modifier.size(width, 14.dp))
    }
}

@Composable
fun HeroSkeleton(badge: Dp, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Bone(Modifier.size(128.dp, 64.dp), MaterialTheme.shapes.large)
            Bone(Modifier.size(120.dp, 24.dp))
            Bone(Modifier.size(208.dp, 16.dp))
        }
        Bone(Modifier.size(badge), MaterialShapes.Cookie12Sided.toShape())
    }
}

@Composable
fun NowSkeleton(bottom: Dp) {
    val gutter = Modifier.padding(horizontal = SkyGutter)
    Skeleton(stringResource(R.string.loading), Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(top = HeroTop, bottom = bottom + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(ForecastSpacing),
            userScrollEnabled = false,
        ) {
            item {
                Column(gutter.padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Bone(Modifier.size(168.dp, 104.dp), MaterialTheme.shapes.extraLarge)
                    Bone(Modifier.size(136.dp, 28.dp))
                    Bone(Modifier.size(208.dp, 20.dp))
                    Bone(Modifier.size(232.dp, 16.dp))
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Bone(Modifier.padding(horizontal = 24.dp).size(64.dp, 16.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        userScrollEnabled = false,
                    ) {
                        items(6) {
                            Column(
                                Modifier.width(64.dp).padding(vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Bone(Modifier.size(24.dp, 14.dp))
                                Bone(Modifier.size(24.dp))
                                Bone(Modifier.size(32.dp, 18.dp))
                                Bone(Modifier.size(24.dp, 12.dp))
                            }
                        }
                    }
                }
            }
            item {
                SkeletonCard(gutter) {
                    Column(Modifier.padding(24.dp)) {
                        LabelBone(80.dp)
                        Bone(Modifier.padding(top = 16.dp).fillMaxWidth(0.85f).height(28.dp))
                        Bone(Modifier.padding(top = 10.dp).fillMaxWidth(0.6f).height(28.dp))
                        Bone(Modifier.padding(top = 24.dp).fillMaxWidth().height(132.dp), MaterialTheme.shapes.large)
                        Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            repeat(5) { Bone(Modifier.size(28.dp, 12.dp)) }
                        }
                    }
                }
            }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(2) {
                        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(2) {
                                SkeletonCard(Modifier.weight(1f).fillMaxHeight().height(236.dp)) {
                                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        LabelBone(56.dp)
                                        Bone(Modifier.size(80.dp, 24.dp))
                                        Bone(Modifier.fillMaxWidth(0.8f).height(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { ListSkeleton(4, gutter) }
        }
    }
}

@Composable
fun ListSkeleton(count: Int, modifier: Modifier = Modifier, title: Boolean = true) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (title) Bone(Modifier.padding(horizontal = 8.dp).size(112.dp, 16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            repeat(count) { index ->
                SegmentedListItem(
                    shapes = ListShapes(index, count),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    leadingContent = { Bone(Modifier.size(24.dp)) },
                    supportingContent = { Bone(Modifier.padding(top = 6.dp).size(if (index % 2 == 0) 144.dp else 112.dp, 12.dp)) },
                ) {
                    Bone(Modifier.size(if (index % 2 == 0) 88.dp else 120.dp, 16.dp))
                }
            }
        }
    }
}

@Composable
fun RainCardSkeleton() {
    Skeleton(stringResource(R.string.loading)) {
        SkeletonCard(shape = MaterialTheme.shapes.extraLargeIncreased) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Bone(Modifier.size(64.dp), MaterialShapes.Cookie9Sided.toShape())
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Bone(Modifier.size(72.dp, 14.dp))
                        Bone(Modifier.size(200.dp, 24.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bone(Modifier.size(136.dp, 40.dp))
                    Bone(Modifier.size(152.dp, 40.dp))
                }
            }
        }
    }
}

@Composable
fun RadarPanelSkeleton() {
    Skeleton(stringResource(R.string.loading)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bone(Modifier.size(168.dp, 24.dp))
                    Bone(Modifier.size(128.dp, 14.dp))
                }
                Bone(Modifier.size(56.dp))
            }
            Bone(Modifier.fillMaxWidth().height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(3) { Bone(Modifier.size(36.dp, 12.dp)) }
            }
            Bone(Modifier.fillMaxWidth().height(8.dp))
        }
    }
}

@Composable
fun PastDaySkeleton() {
    Skeleton(stringResource(R.string.loading)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HeroSkeleton(96.dp, Modifier.padding(horizontal = 8.dp))
            SkeletonCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LabelBone(160.dp)
                    Bone(Modifier.size(208.dp, 24.dp))
                    Bone(Modifier.fillMaxWidth(0.75f).height(16.dp))
                    Bone(Modifier.fillMaxWidth(0.9f).height(14.dp))
                    Bone(Modifier.size(152.dp, 12.dp))
                }
            }
        }
    }
}
