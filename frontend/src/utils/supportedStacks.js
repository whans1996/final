// 분석할 수 있는 코드 (WP-12b AC7, B4). 랜딩 "분석할 수 있는 코드" 절·도움말 FAQ·분석 요청 화면(WP-4 U1)이 같이 쓴다.
// 정본은 BE 분석기다. 바뀌면 여기를 고친다 (12-06 대조):
// - 받는 파일: pipeline/ZipArchiveReader SUPPORTED_EXTENSIONS·SUPPORTED_NAMES. 그 밖 확장자는 읽지 않는다
// - 구조·흐름: structure/java(JavaStructureReader)·structure/xml(MyBatisXmlReader, mapper 폴더 XML)·
//   structure/js(JsModuleReader: js·mjs·ts·tsx·jsx·vue script)·structure/http(FE 요청 → BE API 연결). 개념 범주는 ConceptCatalogFilter
// - 저장소 주소: fetch/RepositoryUrl (github.com·gitlab.com 공개 저장소만, 비공개는 ANALYSIS_004)
// - ZIP 한도: application.yml spring.servlet.multipart.max-file-size 10MB (COMMON_413)

/** 구조(파일 사이 연결)·실행 흐름까지 보는 스택. files는 확장자 */
export const STRUCTURE_STACKS = [
  { name: 'Java · Spring Boot', files: ['.java'] },
  { name: 'MyBatis XML 매퍼', files: ['.xml'] },
  { name: 'Vue', files: ['.vue'] },
  { name: 'JavaScript · TypeScript · React', files: ['.js', '.mjs', '.ts', '.tsx', '.jsx'] },
]

/** 받아서 설명·요약만 하는 설정·SQL·문서 파일 (구조 연결은 없다) */
export const SUMMARY_ONLY = [
  '.yml',
  '.yaml',
  '.properties',
  '.sql',
  '.md',
  'build.gradle',
  'build.gradle.kts',
  'package.json',
  'Dockerfile',
  '.github/workflows',
]

export const UNREAD_NOTE = '그 밖의 언어(Python·Go 등)는 아직 읽지 않아요.'

/** 주소로 받는 저장소 서비스 */
export const REPO_HOSTS = ['github.com', 'gitlab.com']

export const MAX_ZIP_MB = 10

export const PRIVATE_REPO_NOTE =
  '비공개 저장소는 주소로 받을 수 없어요. 필요한 코드만 ZIP으로 올려 주세요.'
