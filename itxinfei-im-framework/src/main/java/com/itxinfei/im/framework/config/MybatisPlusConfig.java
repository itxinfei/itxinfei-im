package com.itxinfei.im.framework.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import javax.sql.DataSource;
import com.github.pagehelper.PageInterceptor;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.injector.DefaultSqlInjector;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.util.StringUtils;

/**
 * MyBatis-Plus 配置
 *
 * <p>统一 ORM：由 MP 接管 SqlSessionFactory，原生 XML Mapper 与 IM 的 BaseMapper 共用一套。
 * 显式声明 {@link MybatisSqlSessionFactoryBean} 以兼容基座既有的 typeAliases/mapperLocations/configLocation 约定，
 * 并通过 {@link GlobalConfig} 启用 BaseMapper 内置方法注入。
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
public class MybatisPlusConfig
{
    @Autowired
    private Environment env;

    /**
     * MP 全局配置：启用 SqlInjector（BaseMapper 内置方法）
     */
    @Bean
    public GlobalConfig globalConfig()
    {
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setDbConfig(new GlobalConfig.DbConfig());
        globalConfig.setSqlInjector(new DefaultSqlInjector());
        return globalConfig;
    }

    /**
     * MP 分页插件
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor()
    {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }

    /**
     * SqlSessionFactory：MP 实现，接管原生 MyBatis 配置
     */
    @Bean
    public MybatisSqlSessionFactoryBean sqlSessionFactory(DataSource dataSource,
            GlobalConfig globalConfig, MybatisPlusInterceptor interceptor) throws Exception
    {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setGlobalConfig(globalConfig);
        // MP 拦截器负责 IPage 分页；PageHelper 拦截器负责若依既有的 PageHelper.startPage/orderBy 链路，两者并存
        factory.setPlugins(interceptor, buildPageHelperInterceptor());

        String typeAliasesPackage = env.getProperty("mybatis-plus.type-aliases-package");
        if (StringUtils.hasText(typeAliasesPackage))
        {
            factory.setTypeAliasesPackage(typeAliasesPackage);
        }

        String mapperLocations = env.getProperty("mybatis-plus.mapper-locations");
        if (StringUtils.hasText(mapperLocations))
        {
            factory.setMapperLocations(resolveMapperLocations(StringUtils.commaDelimitedListToStringArray(mapperLocations)));
        }

        String configLocation = env.getProperty("mybatis-plus.config-location");
        if (StringUtils.hasText(configLocation))
        {
            factory.setConfigLocation(new DefaultResourceLoader().getResource(configLocation));
        }
        return factory;
    }

    /**
     * PageHelper 分页拦截器：规范禁用 pagehelper-spring-boot-starter，改为手动注册。
     * 属性与若依默认口径一致，可由 application.yml 的 pagehelper.* 覆盖。
     */
    private org.apache.ibatis.plugin.Interceptor buildPageHelperInterceptor()
    {
        PageInterceptor interceptor = new PageInterceptor();
        Properties props = new Properties();
        props.setProperty("helperDialect", env.getProperty("pagehelper.helperDialect", "mysql"));
        props.setProperty("reasonable", env.getProperty("pagehelper.reasonable", "true"));
        props.setProperty("supportMethodsArguments", env.getProperty("pagehelper.supportMethodsArguments", "false"));
        props.setProperty("params", env.getProperty("pagehelper.params", "count=countSql"));
        interceptor.setProperties(props);
        return interceptor;
    }

    /**
     * 解析 mapper XML 位置（支持 classpath* 通配）
     */
    private Resource[] resolveMapperLocations(String[] mapperLocations)
    {
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        List<Resource> resources = new ArrayList<>();
        for (String mapperLocation : mapperLocations)
        {
            try
            {
                resources.addAll(Arrays.asList(resolver.getResources(mapperLocation)));
            }
            catch (IOException e)
            {
                // 忽略无匹配的路径
            }
        }
        return resources.toArray(new Resource[0]);
    }
}
