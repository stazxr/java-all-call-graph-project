package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceArgumentResolver;
import java.util.*;
import com.adrninistrator.javacg2.common.enums.JavaCG2CallTypeEnum;

/** Uses existing verified path argument resolution; caller supplies the real native path. */
public final class LiteFlowJacgEntryAdapter {
    private final MethodCallHandler calls; private final ResourceArgumentResolver arguments; private final LiteFlowEntryResolver resolver;
    public LiteFlowJacgEntryAdapter(MethodCallHandler calls,ResourceArgumentResolver arguments,LiteFlowEntryResolver resolver){this.calls=calls;this.arguments=arguments;this.resolver=resolver;}
    private static final Set<String> INSTRUCTION_TYPES = Collections.unmodifiableSet(new HashSet<>(JavaCG2CallTypeEnum.getExistsInstructionList()));
    static boolean isInstructionCall(String type) { return type != null && INSTRUCTION_TYPES.contains(type); }
    public LiteFlowEntryResolver.Result resolve(String rootHash,List<Integer> path){
        return resolve(rootHash,path,new ArrayList<String>());
    }
    LiteFlowEntryResolver.Result resolve(String rootHash,List<Integer> path,List<String> warnings){
        if(path==null || path.isEmpty()){warnings.add("ENTRY_PATH_EMPTY");return null;}
        String hash=rootHash; WriteDbData4MethodCall call=null;
        for(Integer id:path){
            if(id==null){warnings.add("ENTRY_CALL_ID_NULL");return null;}
            call=calls.queryMethodCallByCallId(id);
            if(call==null){warnings.add("ENTRY_CALL_NOT_FOUND: "+id);return null;}
            if(call.getEnabled()!=1){warnings.add("ENTRY_CALL_DISABLED: "+id);return null;}
            if(!Objects.equals(hash,call.getCallerMethodHash())){warnings.add("ENTRY_CALL_HASH_MISMATCH: "+id);return null;}
            if(!isInstructionCall(call.getCallType())){warnings.add("ENTRY_CALL_TYPE_UNSUPPORTED: "+id+" | "+call.getCallType());return null;}
            hash=call.getCalleeMethodHash();
        }
        LiteFlowEntryResolver.Result result=resolver.resolve(call.getCallId(),call.getCallerMethodHash(),call.getCalleeFullMethod(),position->{
            ResourceArgumentResolver.Resolution r=arguments.resolve(rootHash,path,position);
            return new LiteFlowEntryResolver.Values(r.values,r.warnings);
        });
        if(result==null)warnings.add("ENTRY_RULE_NOT_MATCHED: "+path);
        return result;
    }
}
