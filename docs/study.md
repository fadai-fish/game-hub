##12.11
浏览器存储与自动携带机制cookie:
    -浏览器本地存的一小段数据，每次请求sessionid带给服务器，让服务器认出你属于哪个会话。
    -但是也不只能用来存sessionnD，它还可以存比如语言和主题偏好，只需要浏览器本地存小数据，每次请求自动带上都可以用cookie。
    -不能让浏览器带UserID，因为这个会被改不安全，所以让他带一个sessionID，然后这个sessionID服务器端也可以进行控制，然后也会过期，所以不太重要。
服务端会话数据session: 
    -就是服务器端存的一份用户数据，用于在多次请求之间记住用户的状态，比如说登录了，购物车有啥。
    -因为存在服务器端，所以它是会超时销毁或者用户主动销毁或者服务器重启会销毁。
身份凭证token：
    -客户端用证明身份或权限的凭证。
    -它可以是一个随机字符串，由服务端查表验证，也可以是向JWT这样的自包含令牌。
    -可以放在 Authorization 请求头中，也可以放进 Cookie。
浏览器本地存储机制localStorage：
    -如何在客户端保存凭证？
jwt:
    - JWT = BASE64URL(HEADER) + "." + BASE64URL(PAYLOAD) + "." + BASE64URL(SIGNATURE)
    其中：
    -HEADER    = {"alg":"HS256","typ":"JWT"}
    -PAYLOAD   = {"sub":"1","roles":["USER"],"iat":1700000000,"exp":1700003600}
    -SIGNATURE = HMAC-SHA256(密钥, BASE64URL(HEADER) + "." + BASE64URL(PAYLOAD))
jwt缺点：
    -旧令牌只能过期了才能失效，除非额外查库（黑名单，权限表）