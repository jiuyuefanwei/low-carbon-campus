# 测试报告归档

2026-12-30 在项目根目录执行 `mvn clean test`，随后执行 `mvn -q package`。
两次测试均为 98 例通过，0 失败、0 错误、0 跳过；Jar 构建成功。

本目录的 17 份 XML 由 Maven Surefire 3.2.5 自动生成，未手工修改。

| 测试类 | 用例数 | 失败 | 错误 | 跳过 | XML |
| --- | ---: | ---: | ---: | ---: | --- |
| `campus.common.DatabaseManagerTest` | 1 | 0 | 0 | 0 | `TEST-campus.common.DatabaseManagerTest.xml` |
| `campus.common.SessionAndLogTest` | 2 | 0 | 0 | 0 | `TEST-campus.common.SessionAndLogTest.xml` |
| `campus.EndToEndFlowTest` | 1 | 0 | 0 | 0 | `TEST-campus.EndToEndFlowTest.xml` |
| `campus.item.CategoryDAOTest` | 2 | 0 | 0 | 0 | `TEST-campus.item.CategoryDAOTest.xml` |
| `campus.item.CategoryServiceTest` | 6 | 0 | 0 | 0 | `TEST-campus.item.CategoryServiceTest.xml` |
| `campus.item.FavoriteDAOTest` | 2 | 0 | 0 | 0 | `TEST-campus.item.FavoriteDAOTest.xml` |
| `campus.item.ItemDAOTest` | 4 | 0 | 0 | 0 | `TEST-campus.item.ItemDAOTest.xml` |
| `campus.item.ItemFilterTest` | 4 | 0 | 0 | 0 | `TEST-campus.item.ItemFilterTest.xml` |
| `campus.item.ItemServiceTest` | 15 | 0 | 0 | 0 | `TEST-campus.item.ItemServiceTest.xml` |
| `campus.stats.CategoryFactorEstimatorTest` | 3 | 0 | 0 | 0 | `TEST-campus.stats.CategoryFactorEstimatorTest.xml` |
| `campus.stats.StatsServiceTest` | 5 | 0 | 0 | 0 | `TEST-campus.stats.StatsServiceTest.xml` |
| `campus.transfer.ConversationServiceTest` | 7 | 0 | 0 | 0 | `TEST-campus.transfer.ConversationServiceTest.xml` |
| `campus.transfer.ReviewServiceTest` | 9 | 0 | 0 | 0 | `TEST-campus.transfer.ReviewServiceTest.xml` |
| `campus.transfer.TradeAndReviewDAOTest` | 6 | 0 | 0 | 0 | `TEST-campus.transfer.TradeAndReviewDAOTest.xml` |
| `campus.transfer.TradeServiceTest` | 10 | 0 | 0 | 0 | `TEST-campus.transfer.TradeServiceTest.xml` |
| `campus.user.UserDAOTest` | 4 | 0 | 0 | 0 | `TEST-campus.user.UserDAOTest.xml` |
| `campus.user.UserServiceTest` | 17 | 0 | 0 | 0 | `TEST-campus.user.UserServiceTest.xml` |
| **合计** | **98** | **0** | **0** | **0** | 17 份 |

构建产物：`target/low-carbon-campus-1.0.0-SNAPSHOT.jar`（16,580,196 字节），交付时定版为 `dist/青叶-1.0.0.jar`。
