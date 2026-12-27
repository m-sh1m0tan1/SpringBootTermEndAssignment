# CLAUDE.md

## プロジェクト概要

Spring WebAPIの最終課題です。題材は「期限付き共有リンク API」で、ログインしたユーザーがファイルやメモを預け、有効期限・閲覧回数の上限つきの共有リンクを発行できます。1つのリンクには、複数のメモとファイルをまとめられます。リンクを知っている人はログインなしで中身を見られます。

設計書と実装計画は、作者の PC の `docs/` にだけあります（git では追跡しません）。

- 設計書: [docs/superpowers/specs/2026-11-24-expiring-share-link-design.md](docs/superpowers/specs/2026-11-24-expiring-share-link-design.md)
- 実装計画: [docs/superpowers/plans/2026-11-24-expiring-share-link.md](docs/superpowers/plans/2026-11-24-expiring-share-link.md)

Spring Boot 4.1.2、Java 17、Maven のプロジェクトです。

- 主な依存: Spring Web MVC、Spring Security、MyBatis、PostgreSQL ドライバ、jjwt、AWS SDK for Java の S3 クライアント、Lombok、devtools。テストは H2（PostgreSQL 互換モード）で動かします
- 画面は `src/main/resources/static/` の HTML と JavaScript で作り、API を呼びます。API は画面からだけでなく、curl や Postman から単体で使えるようにします
- 認証は JWT です。発行と検証は自作のフィルターで行い、OAuth2 Resource Server は使いません。Spring Security は、パスワードのハッシュ化、ログイン時のパスワード照合（`AuthenticationManager` と `UserDetailsService`）、フィルターチェーンの土台に使います
- デプロイは任意で、できるかは未定です。する場合の先は Heroku です。dyno のディスクは再起動で消えるので、ファイルはディスクに保存しません
- テーブルは `src/main/resources/schema.sql` に書き、起動時に作ります（`spring.sql.init.mode=always`、`CREATE TABLE IF NOT EXISTS`）
- テーブルは `users`、`memos`、`files`、`share_links` と、リンクに含めるメモ・ファイルを持つ中間テーブル `share_link_memos`、`share_link_files` です。`memos`・`files`・`share_links` は持ち主の `owner_id` を持ちます（中身がすべて削除されたリンクでも、持ち主がわかるようにするためです）。閲覧回数と上限は、リンク全体で数えます
- ファイル本体は Backblaze B2 に置き、DB の `files` にはファイルの情報と `storage_key` だけを持ちます
- リンクを受け取った人は、中身を ZIP で一括して受け取ります。閲覧回数は ZIP を1回受け取るごとに 1 増え、中身の名前の一覧を見るだけでは増えません。発行したリンクの中身は後から追加・削除できません（メモやファイル自体を削除すると、リンクからも消えます）。中身が 0 件になったリンクは 404 です

## 作業の分担（必ず守る）

- **`src/main/java` 配下のファイルは、Claude は作成も編集もしません。** 作者に明示的に頼まれた場合も同じです。ここは作者（このリポジトリの開発者）が学習のために自分で書きます。Claude は説明、レビュー、チャット上でのコード例の提示までにとどめます
- Claude が作成・編集してよいのは、テスト（`src/test/java`、`src/test/resources`）、`src/main/resources`（設定、`schema.sql`、画面）、`pom.xml`、ドキュメント、Heroku 用のファイルです
- 進め方は「Claude が失敗するテストを書く → 作者が本番コードを書いて通す → Claude がレビューする」です

## 実装の決まり

### パッケージ

`com.example.springboottermendassignment` の下に、層ごとのパッケージを置きます: `controller`、`service`、`repository`、`mapper`、`entity`、`dto`、`security`、`config`、`exception`（`exception/handler`）。例外として、認証に使うクラスは、controller や service も含めて、基本的に `auth` に置きます（例: `AuthenticationController`、`AuthenticationService`、`JwtService`、`CustomUserDetails`）。`security` には、アプリ全体のアクセス制御を設定する `SecurityConfig` を置きます。

### 層と DI

- 呼び出しは controller → service → repository → mapper の一方向で、層を飛ばしません。service から別の service は呼ばず、必要な repository を直接持ちます
- 各層は、ひとつ下の層だけを `private final` のフィールドに持ち、コンストラクタで受け取ります。どの部品を使っているかがコードを見て一目でわかるように、コンストラクタは手で書きます。`@RequiredArgsConstructor` やフィールドへの `@Autowired` は使いません
- 層に属さない部品（`PasswordEncoder`、`AuthenticationManager`、`UserDetailsService` の実装、JWT を扱う `JwtService`、共有トークンの生成・ハッシュ、共有リンクの期限判定に使う `Clock`、B2 に接続する `S3Client`）は `auth`、`security`、`config` のどれかに置き、必要なクラスがコンストラクタで受け取ります

### mapper・repository・service

- `mapper` には `@Mapper` を付けたインターフェースを置きます。SQL は XML ファイルではなく、メソッドに `@Select`、`@Insert`、`@Update`、`@Delete` で書きます。`map-underscore-to-camel-case=true` で、`snake_case` のカラムを `camelCase` のフィールドに対応させます
- `repository` には `@Repository` を付けたクラスを置き、mapper を呼び出します。ファイル本体の保存は例外で、`FileStorageRepository` が mapper の代わりに `S3Client` で B2 を操作します。インターフェースは作らず、テストでは `@MockitoBean` で差し替えます
- mapper と repository のメソッド名は、「動詞 + 対象 + 条件」の順にします。動詞は `insert`・`select`・`update`・`delete` のどれかです（例: `insertUser`、`selectUserByMail`、`selectMemoByIdAndOwnerId`、`updateShareLinkRevokedByIdAndOwnerId`、`deleteFileByIdAndOwnerId`）。一覧（`List`）を返すメソッドは対象を複数形にします（例: `selectMemosByOwnerId`）。`selectExists〇〇By…` は `boolean` を返します（例: `selectExistsUserByMail`）。service・controller などのメソッド名と、DB ではなく B2 を操作する `FileStorageRepository`（`save`・`load`・`delete`）は、この決まりの対象外です
- `@Transactional` は service のメソッドに付けますが、そのメソッドで SQL を2件以上発行する場合だけにします（ループで同じ SQL を何度も発行する場合も含みます）。SQL が1件だけのメソッドには付けません

### controller

- `@RestController` のクラスには、必ず `/api` で始まるパスの `@RequestMapping` を付けます（例: `@RequestMapping("/api/memos")`）
- メソッドは `ResponseEntity` を返し、ステータスコードを明示します（例: `ResponseEntity.ok(...)`、`ResponseEntity.status(HttpStatus.CREATED).body(...)`、`ResponseEntity.noContent().build()`）。「見つからない」などのエラーは controller で返さず、service が例外を投げ、ハンドラが返します
- 取得は `@GetMapping`、作成は `@PostMapping`、更新は `@PutMapping`、削除は `@DeleteMapping` を使います。共有リンクの無効化は、SQL は `@Update` ですが、エンドポイントは `@DeleteMapping` にします
- ログイン中のユーザーは `@AuthenticationPrincipal CustomUserDetails currentUser` で受け取り、service には `currentUser.getId()` を渡します。ユーザー ID をリクエストの本文やパスから受け取りません

### 認証

- ログイン中のユーザーは、JWT のメールアドレスをもとに DB から特定します
- JWT は `subject`（メールアドレス）、`issuedAt`、`expiration` だけを持ち、HS256 で署名します。メールアドレス（`users.mail`）は unique なので、これでユーザーがひとつに決まります。表示名（`users.name`）は 32 文字以内の自由な文字列で、重複してもかまいません（共有リンクを受け取る人に「誰から共有されたか」として見せます）。メールアドレスは前後の空白を除き、小文字にそろえてから、チェック・保存・ログインに使います。パスワードのハッシュは `users.password` に保存します。`loadUserByUsername` や `getUsername` は Spring Security が決めたメソッド名で、username（ログイン ID）としてメールアドレスを扱います
- JWT の作成、データの取り出し、検証、秘密鍵の生成（`JWT_SECRET` の Base64 デコード）は、すべて `auth` パッケージの `JwtService` で行います。名前は Service ですが、層としての service ではなく部品として扱うので、`AuthenticationService` から呼んでかまいません（service から service を呼ばない決まりの対象外です）
- ログインは `AuthenticationService` が `AuthenticationManager.authenticate` を呼び、成功したら `JwtService.generateToken` でトークンを返します。パスワードが違う・ユーザーがいない場合は `BadCredentialsException` が出て、ハンドラが 401 を返します
- `JwtAuthenticationFilter` が `JwtService.getMailFromToken` でメールアドレスを取り出し、`UserDetailsService.loadUserByUsername` で `users` テーブルから該当ユーザーを引き、`JwtService.isValidToken` で確かめてから `SecurityContextHolder` に入れます
- フィルターは `DispatcherServlet` より手前で動くので、フィルターで出た例外は `@RestControllerAdvice` のハンドラに届きません。フィルターでは `JwtException`・`IllegalArgumentException`・`UsernameNotFoundException` を catch し、認証を入れずに次へ渡します。認証が必要な API なら Spring Security が 401 を返します
- ログイン中のユーザーは、`UserDetails` を実装した `CustomUserDetails`（ID を持つ）です。持ち主のチェックはこの ID で行います

### dto・entity

- 入力は entity で直接受けません。API の入力は `dto` のクラスで受け、service で entity に詰め替えます
- レスポンスも entity ではなく、`dto` のクラスを `ResponseEntity` に入れて返します

### 入力チェック

- 形式のチェック（必須、文字数、使える文字など）も業務のチェック（重複など）も、service に `if` 文で書きます。最初に引っかかったところで例外を投げます。`@Valid` と Bean Validation のアノテーションは使いません

### 例外処理

- service は、入力エラー（400）、見つからない（404）、重複（409）、期限切れなどで使えない（410）を、独自の例外（`exception` パッケージ）で投げます。ログイン失敗（401）は、Spring Security の `BadCredentialsException` をそのままハンドラで受けます
- 独自の例外は、「何が、どうなったのか」がわかる名前にします（例: `MemoNotFoundException`、`DuplicateMailException`）。`NotFoundException` のように、対象がわからない名前は使いません。ハンドラの名前は「例外名 + `Handler`」です（例: `MemoNotFoundExceptionHandler`）
- 他人のデータへのアクセスは「見つからない」（404）として扱います。データが存在することを知られないためです
- ハンドラは `exception/handler` に置き、例外ごとに別のクラスにします。1つのクラスは、1つの例外だけを受け持ちます
- ハンドラは `@RestControllerAdvice` で受け、`new ResponseEntity<>(e.getMessage(), HttpStatus.NOT_FOUND)` のように、文言の文字列とステータスコードを返します。アップロードサイズ超過（`MaxUploadSizeExceededException`）は 413 です
- `Exception` をまとめて受け取る処理は書きません。予期しないエラーは Spring Boot の標準の動きに任せます

## コマンド

Maven Wrapper を使います。PowerShell では `.\mvnw.cmd` です。

```powershell
.\mvnw.cmd spring-boot:run                 # アプリを起動
.\mvnw.cmd test                            # 全テストを実行
.\mvnw.cmd test -Dtest=SpringBootTermEndAssignmentApplicationTests              # 1クラスだけ実行
.\mvnw.cmd test -Dtest=SpringBootTermEndAssignmentApplicationTests#contextLoads # 1メソッドだけ実行
.\mvnw.cmd package                         # 実行可能 JAR を target/ に生成
```

テストは H2 で動くので、PostgreSQL や環境変数は要りません（設定は `src/test/resources/application.properties`）。アプリの起動には、PostgreSQL と「秘密情報」に挙げた環境変数が必要です。

lint やフォーマッタの設定はありません。

## 秘密情報

- DB の接続先は環境変数で渡します（`DATABASE_HOST`、`DATABASE_PORT`、`DATABASE_NAME`、`DATABASE_USERNAME`、`DATABASE_PASSWORD`）
- JWT の署名鍵は環境変数 `JWT_SECRET`（プロパティ名は `jwt.secret`）で渡します。値はランダムな 32 バイト以上を Base64 にした文字列で、アプリはこれをデコードして HS256 の鍵にします
- JWT の有効期間は環境変数 `JWT_EXPIRATION`（プロパティ名は `jwt.expiration`、ミリ秒）で渡します
- B2 の接続情報は環境変数 `B2_ENDPOINT`、`B2_REGION`、`B2_BUCKET`、`B2_KEY_ID`、`B2_APPLICATION_KEY`（プロパティ名は `b2.*`）で渡します
- これらの環境変数の値は、age で暗号化して `fnox.toml` に入れています
- `application.properties` に秘密情報を直接書きません
- DB の接続には `DATABASE_*` を使います。Heroku 向けの接続設定は、デプロイする場合に決めます

## 注意点

- `.gitignore` は許可リスト方式です。先頭の `*` ですべて無視し、`!` で指定したもの（`src/`、`pom.xml`、`mvnw` など）だけを追跡します。トップレベルに作った `Procfile`・`system.properties` などは、`.gitignore` に `!/<パス>` を追加しない限り追跡されません
- `docs/` は、設計や計画のスキルが作る文書の置き場です。スキルを使うたびに増えるので、git では追跡しません。`.gitignore` に `docs/` を追加しないでください
- 作者が明示的に指示しない限り、`.gitignore` に新しいファイルやディレクトリを追加しないでください
- `.gitattributes` で改行コードを固定しています
