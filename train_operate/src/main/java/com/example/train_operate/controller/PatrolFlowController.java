package com.example.train_operate.controller;

import com.example.train_operate.util.Result;
import com.example.train_operate.util.UserHolder;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/task/flows")
public class PatrolFlowController {
    public record Item(String g, String title, String q, List<String> guide, String stepId) {}
    public record Revision(int baseVersion, List<Item> steps) {}
    public record Book(String id, String name, int version, List<Item> q) {}
    public record Change(String id, int version, int index, Item item) {}
    public record Choice(String id) {}
    public record Entry(String taskId, String id, int version, List<Integer> answers,
                        Map<String,String> remarks, Map<String,List<String>> photos) {}
    private final JdbcTemplate db;
    private final ObjectMapper mapper;
    private final TransactionTemplate tx;
    private final List<Book> seeds;
    private volatile boolean ready;

    public PatrolFlowController(JdbcTemplate db, ObjectMapper mapper, TransactionTemplate tx) throws IOException {
        this.db=db;
        this.mapper=mapper;
        this.tx=tx;
        try(var in=new ClassPathResource("patrol-templates.json").getInputStream()){
            seeds=mapper.readValue(in,new TypeReference<List<Book>>(){});
        }
    }
    private boolean admin(){return Integer.valueOf(1).equals(UserHolder.getUser().getIdentity());}
    private int owner(){return UserHolder.getUser().getId();}
    private String json(Object o){
        try{return mapper.writeValueAsString(o);}catch(IOException ex){throw new IllegalStateException(ex);}
    }
    private <T> T parse(String s,Class<T> t){
        try{return mapper.readValue(s,t);}catch(IOException ex){throw new IllegalStateException(ex);}
    }

    // DDL runs only for a missing installation, never inside a publish/submit transaction.
    private synchronized void init(){
        if(ready)return;
        Integer tables=db.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('tb_patrol_template_version','tb_patrol_default','tb_patrol_submission')",Integer.class);
        if(!Integer.valueOf(3).equals(tables)){
            try(var in=new ClassPathResource("patrol-schema.sql").getInputStream()){
                for(String stmt:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if(!stmt.isBlank())db.execute(stmt);
            }catch(IOException e){throw new IllegalStateException(e);}
        }
        tx.executeWithoutResult(s->{
            for(Book book:seeds)
                db.update("INSERT INTO tb_patrol_template_version(flow_id,revision,payload,editor_id) VALUES(?,1,?,0) ON DUPLICATE KEY UPDATE revision=revision",book.id(),json(book));
            db.update("INSERT INTO tb_patrol_default(scope_id,flow_id) VALUES('local','ctcs') ON DUPLICATE KEY UPDATE scope_id=scope_id");
        });
        ready=true;
    }
    private Book read(String id,Integer version){
        var found=version==null
            ?db.queryForList("SELECT payload FROM tb_patrol_template_version WHERE flow_id=? ORDER BY revision DESC LIMIT 1",String.class,id)
            :db.queryForList("SELECT payload FROM tb_patrol_template_version WHERE flow_id=? AND revision=?",String.class,id,version);
        if(found.isEmpty())return null;
        Book book=parse(found.get(0),Book.class);
        // Derive stable IDs for old payloads without rewriting published history.
        List<Item> rows=new ArrayList<>();
        for(Item x:book.q()){
            if(x.stepId()==null){
                String key=book.id()+":"+book.version()+":"+rows.size();
                String stepId=UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
                x=new Item(x.g(),x.title(),x.q(),x.guide(),stepId);
            }
            rows.add(x);
        }
        return new Book(book.id(),book.name(),book.version(),rows);
    }
    @GetMapping
    public Result<?> list(){
        init();
        return Result.ok(Map.of("defaultId",db.queryForObject("SELECT flow_id FROM tb_patrol_default WHERE scope_id='local'",String.class),
            "books",seeds.stream().map(b->read(b.id(),null)).toList(),"canEdit",admin()));
    }
    private static boolean text(String s,int n){return s!=null&&!s.isBlank()&&s.length()<=n;}
    private boolean validContent(Item x){
        return x!=null && text(x.title(),40) && text(x.q(),200) && x.guide()!=null &&
                x.guide().size()==4 && x.guide().stream().allMatch(v->text(v,400));
    }

    @PutMapping("/{id}/steps")
    public Result<?> publish(@PathVariable("id") String id, @RequestBody Revision revision){
        if(!admin())return Result.fail(403,"仅管理员可发布");
        init();
        Book book=read(id,null);
        if(book==null || !book.id().equals(id))return Result.fail(400,"无效流程");
        if(book.version()!=revision.baseVersion())return conflict();
        List<Item> rows=revision.steps();
        // Photo keys in submitted records have at most four digits.
        if(rows==null || rows.isEmpty() || rows.size()>9999)return Result.fail(400,"流程须包含 1 至 9999 项");
        Map<String,Integer> groups=new LinkedHashMap<>();
        Map<String,String> original=new HashMap<>();
        for(Item x:book.q()){
            groups.putIfAbsent(x.g(),groups.size());
            original.put(x.stepId(),x.g());
        }
        int last=-1;
        Set<String> ids=new HashSet<>();
        for(Item x:rows){
            if(!validContent(x))return Result.fail(400,"请检查第 "+(ids.size()+1)+" 项的题目和四项指导内容");
            String key=x.stepId();
            if(key==null || !key.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}") || !ids.add(key))
                return Result.fail(400,"步骤标识无效或重复");
            Integer rank=groups.get(x.g());
            if(rank==null || rank<last || !x.g().equals(original.getOrDefault(key,x.g())))
                return Result.fail(400,"请保持原分组及顺序，步骤仅可在组内移动");
            last=rank;
        }
        return saveVersion(book,rows);
    }

    @PutMapping("/step")
    public Result<?> update(@RequestBody Change c){
        if(!admin())return Result.fail(403,"仅管理员可发布");
        init();
        Item x=c.item();
        if(!validContent(x))return Result.fail(400,"请检查题目和四项指导内容");
        Book b=read(c.id(),null);
        if(b==null||c.index()<0||c.index()>=b.q().size())return Result.fail(400,"无效题号");
        if(b.version()!=c.version())return conflict();
        var items=new ArrayList<>(b.q());
        Item old=items.get(c.index());
        Item item=new Item(old.g(),x.title(),x.q(),x.guide(),old.stepId());
        items.set(c.index(),item);
        return saveVersion(b,items);
    }

    // A whole publication is one insert. The composite primary key arbitrates simultaneous writers.
    private Result<?> saveVersion(Book b,List<Item> items){
        if(items.equals(b.q()))return Result.ok(b);
        Book next=new Book(b.id(),b.name(),b.version()+1,items);
        try {
            db.update("INSERT INTO tb_patrol_template_version(flow_id,revision,payload,editor_id) VALUES(?,?,?,?)",next.id(),next.version(),json(next),owner());
        }catch(DuplicateKeyException ex){return conflict();}
        return Result.ok(next);
    }
    private Result<?> conflict(){return Result.fail(409,"版本已更新，请刷新后核对草稿");}
    @PutMapping("/default")
    public Result<?> choose(@RequestBody Choice c){
        if(!admin())return Result.fail(403,"仅管理员可设置默认流程");
        init();
        if(read(c.id(),null)==null)return Result.fail(400,"无效流程");
        db.update("UPDATE tb_patrol_default SET flow_id=? WHERE scope_id='local'",c.id());
        return Result.ok(c.id());
    }
    private boolean validKey(String k,int n){
        return k!=null&&k.matches("[1-9][0-9]*")&&k.length()<5&&Integer.parseInt(k)<=n;
    }
    @PostMapping("/records")
    public Result<?> submit(@RequestBody Entry entry){
        init();
        Book b=read(entry.id(),entry.version());
        if(b==null||!b.id().equals(entry.id())||entry.taskId()==null||
           !entry.taskId().matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")||
           entry.answers()==null||entry.answers().size()!=b.q().size()||
           entry.answers().stream().anyMatch(v->v==null||(v!=0&&v!=1))||
           entry.remarks()==null||entry.photos()==null)return Result.fail(400,"记录不完整或版本不存在");
        int groups=(int)b.q().stream().map(Item::g).distinct().count();
        if(entry.remarks().entrySet().stream().anyMatch(e->!validKey(e.getKey(),groups)||!text(e.getValue(),4000))||
           entry.photos().entrySet().stream().anyMatch(e->!validKey(e.getKey(),b.q().size())||e.getValue()==null||
            e.getValue().size()>100||e.getValue().stream().anyMatch(url->!text(url,2048))))return Result.fail(400,"取证信息无效");
        try{
            db.update("INSERT INTO tb_patrol_submission(task_id,owner_id,flow_id,revision,payload) VALUES(?,?,?,?,?)",entry.taskId(),owner(),b.id(),b.version(),json(entry));
        }catch(DuplicateKeyException ex){
            var old=db.queryForList("SELECT payload FROM tb_patrol_submission WHERE owner_id=? AND task_id=?",String.class,owner(),entry.taskId());
            if(old.isEmpty()||!entry.equals(parse(old.get(0),Entry.class)))return Result.fail(409,"记录已提交，请核对任务编号");
        }
        return Result.ok(entry.taskId());
    }
    @GetMapping("/records")
    public Result<?> records(@RequestParam(name="page",defaultValue="0") int page){
        init();
        if(page<0||page>100000)return Result.fail(400,"页码无效");
        String sql="SELECT s.payload,v.payload,s.owner_id,s.submitted_at FROM tb_patrol_submission s JOIN tb_patrol_template_version v ON s.flow_id=v.flow_id AND s.revision=v.revision WHERE (?=1 OR s.owner_id=?) ORDER BY s.submitted_at DESC,s.task_id DESC LIMIT 15 OFFSET ?";
        return Result.ok(db.query(sql,(rs,i)->Map.of("entry",parse(rs.getString(1),Entry.class),
                "book",parse(rs.getString(2),Book.class),"owner",rs.getInt(3),"time",rs.getString(4)),admin()?1:0,owner(),page*15));
    }
}
